package com.example.lab6;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class StatsActivity extends AppCompatActivity {

    private DatabaseHelper db;

    private TextView tvCalories;
    private TextView tvCount;
    private TextView tvAverage;

    private String login;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        db = new DatabaseHelper(this);

        tvCalories = findViewById(R.id.tvStatsCalories);
        tvCount = findViewById(R.id.tvStatsCount);
        tvAverage = findViewById(R.id.tvStatsAvg);

        setupButtons();
        readSession();
        loadStatistics();
    }

    private void readSession() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        login = prefs.getString("user_login", "guest");
    }

    private boolean isGuest() {
        return login == null || login.trim().isEmpty() || login.equals("guest");
    }

    private void setupButtons() {

        Button btnBack = findViewById(R.id.btnStatsBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(StatsActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        Button btnHome = findViewById(R.id.btnStatsHome);
        if (btnHome != null) {
            btnHome.setOnClickListener(v -> {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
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
        loadStatistics();
    }

    @SuppressLint("SetTextI18n")
    private void loadStatistics() {

        if (isGuest()) {
            if (tvCalories != null) tvCalories.setText("0 ккал");
            if (tvCount != null) tvCount.setText("Количество записей: 0");
            if (tvAverage != null) tvAverage.setText("Средняя порция: 0 ккал");

            Toast.makeText(
                    this,
                    "Войдите в аккаунт для просмотра статистики",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        int totalCalories = 0;
        int count = 0;

        try (Cursor cursor = db.getRation(login)) {

            if (cursor != null && cursor.moveToFirst()) {

                int caloriesIndex = cursor.getColumnIndex("calories");

                if (caloriesIndex < 0) {
                    Toast.makeText(
                            this,
                            "Ошибка структуры данных",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                do {
                    totalCalories += cursor.getInt(caloriesIndex);
                    count++;

                } while (cursor.moveToNext());
            }

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось загрузить статистику",
                    Toast.LENGTH_SHORT
            ).show();
        }

        int average = count > 0 ? totalCalories / count : 0;

        if (tvCalories != null) {
            tvCalories.setText(totalCalories + " ккал");
        }

        if (tvCount != null) {
            tvCount.setText("Количество записей: " + count);
        }

        if (tvAverage != null) {
            tvAverage.setText("Средняя порция: " + average + " ккал");
        }
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}