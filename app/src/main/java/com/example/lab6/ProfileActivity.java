package com.example.lab6;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

public class ProfileActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST = 102;

    private DatabaseHelper db;
    private SharedPreferences prefs;

    private String login;

    private EditText etName;
    private EditText etGoal;
    private EditText etWeight;
    private EditText etHeight;
    private EditText etGoalWeight;

    private SwitchCompat switchDark;
    private SwitchCompat switchMot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        login = prefs.getString("user_login", "guest");

        etName = findViewById(R.id.etProfileName);
        etGoal = findViewById(R.id.etProfileGoal);
        etWeight = findViewById(R.id.etProfileWeight);
        etHeight = findViewById(R.id.etProfileHeight);
        etGoalWeight = findViewById(R.id.etProfileGoalWeight);

        switchDark = findViewById(R.id.switchDarkMode);
        switchMot = findViewById(R.id.switchMotivation);

        setupSwitches();
        setupButtons();
        loadProfile();
    }

    // ==================== ПЕРЕКЛЮЧАТЕЛИ ====================

    private void setupSwitches() {

        if (switchDark != null) {
            switchDark.setOnCheckedChangeListener((button, isChecked) -> {
                prefs.edit()
                        .putBoolean("dark_mode", isChecked)
                        .apply();

                AppCompatDelegate.setDefaultNightMode(
                        isChecked
                                ? AppCompatDelegate.MODE_NIGHT_YES
                                : AppCompatDelegate.MODE_NIGHT_NO
                );
            });
        }

        if (switchMot != null) {
            switchMot.setOnCheckedChangeListener((button, isChecked) -> {
                prefs.edit()
                        .putBoolean("notifications_enabled", isChecked)
                        .apply();

                if (isChecked) {
                    enableNotifications();
                } else {
                    ReminderScheduler.scheduleMotivation(ProfileActivity.this, false);

                    Toast.makeText(
                            ProfileActivity.this,
                            "Мотивационные уведомления отключены",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }
    }

    // ==================== КНОПКИ ====================

    private void setupButtons() {

        Button btnSave = findViewById(R.id.btnSaveProfile);
        if (btnSave != null) {
            btnSave.setOnClickListener(v -> saveProfile());
        }

        Button btnProgress = findViewById(R.id.btnOpenProgress);
        if (btnProgress != null) {
            btnProgress.setOnClickListener(v -> {
                if (isGuest()) {
                    showLoginMessage();
                    return;
                }
                startActivity(new Intent(this, WeightHistoryActivity.class));
            });
        }

        Button btnTest = findViewById(R.id.btnTestNotification);
        if (btnTest != null) {
            btnTest.setOnClickListener(v -> {
                boolean enabled = prefs.getBoolean("notifications_enabled", true);

                if (enabled) {
                    Toast.makeText(
                            this,
                            "Напоминания включены. Следующее придёт автоматически.",
                            Toast.LENGTH_LONG
                    ).show();
                } else {
                    Toast.makeText(
                            this,
                            "Сначала включите мотивационные уведомления.",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        }

        Button btnBack = findViewById(R.id.btnProfileBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }
    }

    // ==================== ЗАГРУЗКА ПРОФИЛЯ ====================

    private void loadProfile() {

        String name = prefs.getString("user_name", "Гость");
        int goal = prefs.getInt("daily_goal", 2500);

        if (etName != null) etName.setText(name);
        if (etGoal != null) etGoal.setText(String.valueOf(goal));

        boolean darkMode = prefs.getBoolean("dark_mode", false);

        // Ставим без триггера listener'а
        if (switchDark != null) {
            switchDark.setOnCheckedChangeListener(null);
            switchDark.setChecked(darkMode);
            setupSwitches(); // возвращает listener
        }

        AppCompatDelegate.setDefaultNightMode(
                darkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        boolean notificationsEnabled = prefs.getBoolean("notifications_enabled", true);

        if (switchMot != null) {
            switchMot.setOnCheckedChangeListener(null);
            switchMot.setChecked(notificationsEnabled);
            setupSwitches(); // возвращает listener
        }

        if (isGuest()) {
            return;
        }

        try (Cursor cursor = db.getUserByLogin(login)) {

            if (cursor != null && cursor.moveToFirst()) {

                int weightIndex = cursor.getColumnIndex("weight");
                int heightIndex = cursor.getColumnIndex("height");
                int goalWeightIndex = cursor.getColumnIndex("goal_weight");

                if (weightIndex >= 0 && etWeight != null) {
                    double weight = cursor.getDouble(weightIndex);
                    if (weight > 0) {
                        etWeight.setText(String.valueOf(weight));
                    }
                }

                if (heightIndex >= 0 && etHeight != null) {
                    double height = cursor.getDouble(heightIndex);
                    if (height > 0) {
                        etHeight.setText(String.valueOf(height));
                    }
                }

                if (goalWeightIndex >= 0 && etGoalWeight != null) {
                    double goalWeight = cursor.getDouble(goalWeightIndex);
                    if (goalWeight > 0) {
                        etGoalWeight.setText(String.valueOf(goalWeight));
                    }
                }
            }

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось загрузить данные профиля",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ==================== СОХРАНЕНИЕ ====================

    private void saveProfile() {

        if (isGuest()) {
            showLoginMessage();
            return;
        }

        if (etName == null || etGoal == null) {
            return;
        }

        String newName = etName.getText().toString().trim();
        String goalText = etGoal.getText().toString().trim();

        if (newName.length() < 2) {
            etName.setError("Введите имя минимум из 2 символов");
            etName.requestFocus();
            return;
        }

        int newGoal;

        try {
            newGoal = Integer.parseInt(goalText);
        } catch (NumberFormatException e) {
            etGoal.setError("Введите целое число");
            etGoal.requestFocus();
            return;
        }

        if (newGoal < 800 || newGoal > 10000) {
            etGoal.setError("Укажите норму от 800 до 10000 ккал");
            etGoal.requestFocus();
            return;
        }

        String weightText = etWeight != null ? etWeight.getText().toString().trim() : "";
        String heightText = etHeight != null ? etHeight.getText().toString().trim() : "";
        String goalWeightText = etGoalWeight != null ? etGoalWeight.getText().toString().trim() : "";

        boolean hasBodyData = !weightText.isEmpty()
                || !heightText.isEmpty()
                || !goalWeightText.isEmpty();

        double weight = 0;
        double height = 0;
        double goalWeight = 0;

        if (hasBodyData) {

            if (weightText.isEmpty()) {
                etWeight.setError("Укажите текущий вес");
                etWeight.requestFocus();
                return;
            }

            if (heightText.isEmpty()) {
                etHeight.setError("Укажите рост");
                etHeight.requestFocus();
                return;
            }

            if (goalWeightText.isEmpty()) {
                etGoalWeight.setError("Укажите желаемый вес");
                etGoalWeight.requestFocus();
                return;
            }

            try {
                weight = parseDouble(weightText);
                height = parseDouble(heightText);
                goalWeight = parseDouble(goalWeightText);
            } catch (NumberFormatException e) {
                Toast.makeText(
                        this,
                        "Проверьте введённые значения",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (weight < 20 || weight > 500) {
                etWeight.setError("Допустимый вес: 20–500 кг");
                etWeight.requestFocus();
                return;
            }

            if (height < 80 || height > 250) {
                etHeight.setError("Допустимый рост: 80–250 см");
                etHeight.requestFocus();
                return;
            }

            if (goalWeight < 20 || goalWeight > 500) {
                etGoalWeight.setError("Допустимый вес: 20–500 кг");
                etGoalWeight.requestFocus();
                return;
            }
        }

        try {
            db.updateProfile(login, newName, newGoal);

            if (hasBodyData) {
                db.updateBodyParams(login, weight, height, goalWeight);
            }

            prefs.edit()
                    .putString("user_name", newName)
                    .putInt("daily_goal", newGoal)
                    .apply();

            Toast.makeText(
                    this,
                    "Настройки профиля сохранены",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось сохранить профиль",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ==================== ВСПОМОГАТЕЛЬНОЕ ====================

    private double parseDouble(String value) {
        return Double.parseDouble(value.trim().replace(',', '.'));
    }

    private boolean isGuest() {
        return login == null ||
                login.trim().isEmpty() ||
                login.equals("guest");
    }

    private void showLoginMessage() {
        Toast.makeText(
                this,
                "Войдите в аккаунт для доступа к этой функции",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void enableNotifications() {

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST
            );
            return;
        }

        ReminderScheduler.scheduleMotivation(this, true);

        Toast.makeText(
                this,
                "Напоминания включены. Интервал — 3 часа.",
                Toast.LENGTH_SHORT
        ).show();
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

                if (prefs.getBoolean("notifications_enabled", true)) {
                    ReminderScheduler.scheduleMotivation(this, true);
                }

            } else {

                if (switchMot != null) {
                    switchMot.setOnCheckedChangeListener(null);
                    switchMot.setChecked(false);
                    setupSwitches();
                }

                prefs.edit().putBoolean("notifications_enabled", false).apply();

                Toast.makeText(
                        this,
                        "Разрешение на уведомления не предоставлено",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}