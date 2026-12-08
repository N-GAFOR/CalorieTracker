package com.example.lab6;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class RationActivity extends AppCompatActivity {

    private DatabaseHelper db;

    private String login;
    private int goal;

    private ListView listRation;
    private TextView tvTotal;
    private TextView tvPercent;

    private static class RationEntry {
        final int id;
        final String name;
        final int calories;

        RationEntry(int id, String name, int calories) {
            this.id = id;
            this.name = name;
            this.calories = calories;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ration);

        db = new DatabaseHelper(this);

        listRation = findViewById(R.id.listRation);
        tvTotal = findViewById(R.id.tvRationTotal);
        tvPercent = findViewById(R.id.tvRationPercent);

        readSession();
        setupButtons();
        refreshRation();
    }

    private void readSession() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        login = prefs.getString("user_login", "guest");
        goal = prefs.getInt("daily_goal", 2500);

        if (goal <= 0) {
            goal = 2500;
        }
    }

    private void setupButtons() {

        Button btnBack = findViewById(R.id.btnRationBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(RationActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        Button btnToProducts = findViewById(R.id.btnRationToProducts);
        if (btnToProducts != null) {
            btnToProducts.setOnClickListener(v -> {
                if (isGuest()) {
                    showLoginMessage();
                    return;
                }
                startActivity(new Intent(this, ProductsActivity.class));
            });
        }

        Button btnClear = findViewById(R.id.btnClearRation);
        if (btnClear != null) {
            btnClear.setOnClickListener(v -> {
                if (isGuest()) {
                    showLoginMessage();
                    return;
                }
                confirmClear();
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (db == null) {
            db = new DatabaseHelper(this);
        }

        readSession();

        if (listRation != null) {
            refreshRation();
        }
    }

    private boolean isGuest() {
        return login == null ||
                login.trim().isEmpty() ||
                login.equals("guest");
    }

    private void showLoginMessage() {
        Toast.makeText(
                this,
                "Войдите в аккаунт для работы с рационом",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("Очистить рацион?")
                .setMessage("Все записи сегодняшнего рациона будут удалены. Продолжить?")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    try {
                        db.clearRation(login);
                        refreshRation();

                        Toast.makeText(
                                this,
                                "Рацион очищен",
                                Toast.LENGTH_SHORT
                        ).show();

                    } catch (Exception e) {
                        Toast.makeText(
                                this,
                                "Не удалось очистить рацион",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    @SuppressLint("SetTextI18n")
    private void refreshRation() {

        if (listRation == null || db == null) {
            return;
        }

        List<RationEntry> entries = new ArrayList<>();
        int sum = 0;

        if (!isGuest()) {
            try (Cursor cursor = db.getRation(login)) {
                if (cursor != null) {
                    int idIndex = cursor.getColumnIndexOrThrow("id");
                    int nameIndex = cursor.getColumnIndexOrThrow("product_name");
                    int caloriesIndex = cursor.getColumnIndexOrThrow("calories");

                    while (cursor.moveToNext()) {
                        int id = cursor.getInt(idIndex);
                        String name = cursor.getString(nameIndex);
                        int calories = cursor.getInt(caloriesIndex);

                        sum += calories;
                        entries.add(new RationEntry(id, name, calories));
                    }
                }
            } catch (Exception e) {
                Toast.makeText(
                        this,
                        "Ошибка загрузки рациона",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }

        int percent = goal > 0
                ? (int) ((long) sum * 100 / goal)
                : 0;

        if (tvTotal != null) {
            tvTotal.setText(sum + " ккал");

            tvTotal.setTextColor(
                    sum > goal ? Color.RED : Color.rgb(46, 125, 50)
            );
        }

        if (tvPercent != null) {
            tvPercent.setText(
                    "Дневная норма: " + goal + " ккал (" + percent + "% нормы)"
            );

            tvPercent.setTextColor(
                    sum > goal ? Color.RED : Color.rgb(100, 100, 100)
            );
        }

        ArrayAdapter<RationEntry> adapter = new ArrayAdapter<RationEntry>(
                this,
                R.layout.item_ration,
                entries
        ) {
            @NonNull
            @Override
            public View getView(
                    int position,
                    @Nullable View convertView,
                    @NonNull ViewGroup parent
            ) {
                View view = convertView;

                if (view == null) {
                    view = LayoutInflater.from(getContext())
                            .inflate(R.layout.item_ration, parent, false);
                }

                RationEntry item = getItem(position);

                if (item == null) {
                    return view;
                }

                TextView tv = view.findViewById(R.id.tvRationItemText);
                Button btnDelete = view.findViewById(R.id.btnDeleteRationItem);

                if (tv != null) {
                    tv.setText(item.name + " — " + item.calories + " ккал");
                }

                if (btnDelete != null) {
                    btnDelete.setVisibility(isGuest() ? View.GONE : View.VISIBLE);

                    btnDelete.setOnClickListener(v -> {
                        if (isGuest()) {
                            showLoginMessage();
                            return;
                        }

                        new AlertDialog.Builder(RationActivity.this)
                                .setTitle("Удалить продукт?")
                                .setMessage("Удалить «" + item.name + "» из рациона?")
                                .setPositiveButton("Удалить", (dialog, which) -> {
                                    try {
                                        db.deleteRationItem(item.id, login);
                                        refreshRation();

                                        Toast.makeText(
                                                RationActivity.this,
                                                "Продукт удалён",
                                                Toast.LENGTH_SHORT
                                        ).show();

                                    } catch (Exception e) {
                                        Toast.makeText(
                                                RationActivity.this,
                                                "Не удалось удалить продукт",
                                                Toast.LENGTH_SHORT
                                        ).show();
                                    }
                                })
                                .setNegativeButton("Отмена", null)
                                .show();
                    });
                }

                return view;
            }
        };

        listRation.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}