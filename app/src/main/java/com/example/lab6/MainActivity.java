package com.example.lab6;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST = 101;

    private DatabaseHelper db;
    private SharedPreferences prefs;

    private TextView tvGreeting;
    private TextView tvConsumed;
    private TextView tvRemaining;
    private CalorieCircleView circleCalories;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvConsumed = findViewById(R.id.tvConsumed);
        tvRemaining = findViewById(R.id.tvRemaining);
        circleCalories = findViewById(R.id.circleCalories);

        setupButtons();
        setupRoleButtons();
        setupMotivationNotifications();
    }

    // ==================== УВЕДОМЛЕНИЯ ====================

    private void setupMotivationNotifications() {
        boolean enabled = prefs.getBoolean("notifications_enabled", true);

        if (!enabled) {
            ReminderScheduler.scheduleMotivation(this, false);
            return;
        }

        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST
                );

                return;
            }
        }

        ReminderScheduler.scheduleMotivation(this, true);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                ReminderScheduler.scheduleMotivation(this, true);

                Toast.makeText(
                        this,
                        "Мотивационные уведомления включены",
                        Toast.LENGTH_SHORT
                ).show();

            } else {
                Toast.makeText(
                        this,
                        "Разрешение на уведомления не предоставлено",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    // ==================== КНОПКИ И НАВИГАЦИЯ ====================

    private void setupButtons() {
        String userLogin = prefs.getString("user_login", "guest");

        View btnQuick1 = findViewById(R.id.btnQuick1);
        if (btnQuick1 != null) {
            btnQuick1.setOnClickListener(v ->
                    quickAdd(userLogin, "Куриная грудка (100г)", 165)
            );
        }

        View btnQuick2 = findViewById(R.id.btnQuick2);
        if (btnQuick2 != null) {
            btnQuick2.setOnClickListener(v ->
                    quickAdd(userLogin, "Лосось запечённый (100г)", 208)
            );
        }

        View btnQuick3 = findViewById(R.id.btnQuick3);
        if (btnQuick3 != null) {
            btnQuick3.setOnClickListener(v ->
                    quickAdd(userLogin, "Банан (1 шт)", 105)
            );
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_home);

            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_home) {
                    return true;
                } else if (id == R.id.nav_products) {
                    startActivity(new Intent(this, ProductsActivity.class));
                    return true;
                } else if (id == R.id.nav_ration) {
                    startActivity(new Intent(this, RationActivity.class));
                    return true;
                } else if (id == R.id.nav_stats) {
                    startActivity(new Intent(this, StatsActivity.class));
                    return true;
                } else if (id == R.id.nav_profile) {
                    startActivity(new Intent(this, ProfileActivity.class));
                    return true;
                }

                return false;
            });
        }

        View btnLogout = findViewById(R.id.btnLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> logout());
        }
    }

    private void logout() {
        ReminderScheduler.scheduleMotivation(this, false);

        prefs.edit()
                .remove("user_login")
                .remove("user_name")
                .remove("daily_goal")
                .remove("role")
                .apply();

        Intent intent = new Intent(this, LoginActivity.class);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void setupRoleButtons() {
        String roleStr = prefs.getString("role", Role.USER.name());
        Role role = Role.fromString(roleStr);

        boolean isAdmin = (role == Role.ADMIN);
        boolean isManager = (role == Role.MANAGER);
        boolean isStaff = isAdmin || isManager;

        View adminDashboard = findViewById(R.id.adminDashboard);
        View userScrollView = findViewById(R.id.userScrollView);
        View bottomNav = findViewById(R.id.bottom_nav);

        if (adminDashboard != null) {
            adminDashboard.setVisibility(isStaff ? View.VISIBLE : View.GONE);
        }
        if (userScrollView != null) {
            userScrollView.setVisibility(isStaff ? View.GONE : View.VISIBLE);
        }
        if (bottomNav != null) {
            bottomNav.setVisibility(isStaff ? View.GONE : View.VISIBLE);
        }

        // Карточки дашборда
        View cardAdmin = findViewById(R.id.cardAdminPanel);
        if (cardAdmin != null) {
            if (isAdmin) {
                cardAdmin.setVisibility(View.VISIBLE);
                cardAdmin.setOnClickListener(v ->
                        startActivity(new Intent(this, AdminPanelActivity.class))
                );
            } else {
                cardAdmin.setVisibility(View.GONE);
            }
        }

        View cardManager = findViewById(R.id.cardManagerPanel);
        if (cardManager != null) {
            if (isAdmin || isManager) {
                cardManager.setVisibility(View.VISIBLE);
                cardManager.setOnClickListener(v ->
                        startActivity(new Intent(this, ManagerPanelActivity.class))
                );
            } else {
                cardManager.setVisibility(View.GONE);
            }
        }

        View cardLogout = findViewById(R.id.cardLogout);
        if (cardLogout != null) {
            cardLogout.setOnClickListener(v -> logout());
        }

        // Старые кнопки скрываем (они не используются)
        Button btnAdmin = findViewById(R.id.btnAdminPanel);
        if (btnAdmin != null) btnAdmin.setVisibility(View.GONE);
        Button btnManager = findViewById(R.id.btnManagerPanel);
        if (btnManager != null) btnManager.setVisibility(View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (prefs == null) {
            prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        }
        if (db == null) {
            db = new DatabaseHelper(this);
        }

        setupRoleButtons();
        updateDashboard();
    }

    // ==================== ДОБАВЛЕНИЕ / ДАШБОРД ====================

    private void quickAdd(String login, String name, int calories) {
        if (db == null) return;

        if (login == null || login.isEmpty() || login.equals("guest")) {
            Toast.makeText(this, "Войдите в аккаунт, чтобы добавлять продукты", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            db.addToRation(login, name, calories);
            Toast.makeText(this, "+" + calories + " ккал (" + name + ")", Toast.LENGTH_SHORT).show();
            updateDashboard();
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось добавить продукт", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateDashboard() {
        if (prefs == null) return;

        String roleStr = prefs.getString("role", Role.USER.name());
        if (Role.fromString(roleStr) == Role.ADMIN || Role.fromString(roleStr) == Role.MANAGER) {
            return; // Сотрудникам калории не нужны
        }

        if (tvGreeting == null) return;

        String name = prefs.getString("user_name", "Пользователь");
        String login = prefs.getString("user_login", "guest");
        int goal = prefs.getInt("daily_goal", 2500);
        if (goal <= 0) goal = 2500;

        tvGreeting.setText("Привет, " + name + "! 🏋️‍♂️");

        int consumed = 0;
        if (login != null && !login.isEmpty() && !login.equals("guest") && db != null) {
            try (Cursor cursor = db.getRation(login)) {
                if (cursor != null) {
                    int caloriesIndex = cursor.getColumnIndex("calories");
                    if (caloriesIndex >= 0) {
                        while (cursor.moveToNext()) {
                            consumed += cursor.getInt(caloriesIndex);
                        }
                    }
                }
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка загрузки рациона", Toast.LENGTH_SHORT).show();
            }
        }

        int remaining = Math.max(0, goal - consumed);
        float progress = (float) consumed / goal;
        progress = Math.min(progress, 1.0f);

        if (circleCalories != null) circleCalories.setProgress(progress);

        if (tvConsumed != null) {
            tvConsumed.setText(consumed + " ккал");
            int textColor = consumed > goal ? ContextCompat.getColor(this, R.color.danger_red) : ContextCompat.getColor(this, R.color.sport_primary);
            tvConsumed.setTextColor(textColor);
        }

        if (tvRemaining != null) {
            tvRemaining.setText("Осталось: " + remaining + " ккал");
        }
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}