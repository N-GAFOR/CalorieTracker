package com.example.lab6;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WeightHistoryActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private String login;

    private TextView tvCurrentWeight;
    private TextView tvBmi;
    private TextView tvGoalProgress;

    private ProgressBar progressGoal;
    private EditText etNewWeight;
    private ListView listWeightHistory;

    private double goalWeight = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weight_history);

        db = new DatabaseHelper(this);

        tvCurrentWeight = findViewById(R.id.tvCurrentWeight);
        tvBmi = findViewById(R.id.tvBmi);
        tvGoalProgress = findViewById(R.id.tvGoalProgress);
        progressGoal = findViewById(R.id.progressGoal);
        etNewWeight = findViewById(R.id.etNewWeight);
        listWeightHistory = findViewById(R.id.listWeightHistory);

        setupButtons();
        readSession();
        loadData();
    }

    private void readSession() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        login = prefs.getString("user_login", "guest");
    }

    private boolean isGuest() {
        return login == null || login.trim().isEmpty() || login.equals("guest");
    }

    private void setupButtons() {

        Button btnBack = findViewById(R.id.btnWeightBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(WeightHistoryActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        Button btnAdd = findViewById(R.id.btnAddWeight);
        if (btnAdd != null) {
            btnAdd.setOnClickListener(v -> addWeight());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (db == null) {
            db = new DatabaseHelper(this);
        }

        readSession();

        if (!isGuest()) {
            loadData();
        }
    }

    private void addWeight() {

        if (isGuest()) {
            Toast.makeText(
                    this,
                    "Войдите в аккаунт, чтобы сохранять вес",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (etNewWeight == null) {
            return;
        }

        String value = etNewWeight.getText()
                .toString()
                .trim()
                .replace(',', '.');

        if (value.isEmpty()) {
            etNewWeight.setError("Введите вес");
            return;
        }

        double weight;

        try {
            weight = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            etNewWeight.setError("Некорректное число");
            return;
        }

        if (Double.isNaN(weight) || Double.isInfinite(weight)
                || weight < 20 || weight > 300) {
            etNewWeight.setError("Вес должен быть от 20 до 300 кг");
            return;
        }

        try {
            db.addWeightRecord(login, weight);

            etNewWeight.setText("");

            Toast.makeText(
                    this,
                    "Вес сохранён: " + weight + " кг",
                    Toast.LENGTH_SHORT
            ).show();

            loadData();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Не удалось сохранить вес",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @SuppressLint("DefaultLocale")
    private void loadData() {

        if (isGuest() || db == null) {
            if (tvCurrentWeight != null) tvCurrentWeight.setText("— кг");
            if (tvBmi != null) tvBmi.setText("Войдите в аккаунт");
            if (tvGoalProgress != null) tvGoalProgress.setText("Войдите в аккаунт");
            if (progressGoal != null) progressGoal.setProgress(0);
            if (listWeightHistory != null) listWeightHistory.setAdapter(null);
            return;
        }

        double currentWeight = 0;
        double height = 0;

        try (Cursor c = db.getUserByLogin(login)) {
            if (c != null && c.moveToFirst()) {
                currentWeight = c.getDouble(c.getColumnIndexOrThrow("weight"));
                height = c.getDouble(c.getColumnIndexOrThrow("height"));
                goalWeight = c.getDouble(c.getColumnIndexOrThrow("goal_weight"));
            }
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Ошибка загрузки профиля",
                    Toast.LENGTH_SHORT
            ).show();
        }

        List<WeightRecord> history = db.getWeightHistory(login);

        if (currentWeight <= 0 && !history.isEmpty()) {
            currentWeight = history.get(0).getWeight();
        }

        if (tvBmi != null) {
            if (currentWeight > 0 && height > 0) {
                double h = height / 100.0;
                double bmi = currentWeight / (h * h);

                tvBmi.setText(
                        String.format(
                                Locale.getDefault(),
                                "ИМТ: %.1f — %s",
                                bmi,
                                bmiCategory(bmi)
                        )
                );
            } else {
                tvBmi.setText("ИМТ: — (укажите вес и рост в профиле)");
            }
        }

        if (tvCurrentWeight != null) {
            tvCurrentWeight.setText(
                    currentWeight > 0
                            ? String.format(Locale.getDefault(), "%.1f кг", currentWeight)
                            : "— кг"
            );
        }

        updateGoalProgress(currentWeight, history);
        setupAdapter(history);
    }

    private void setupAdapter(List<WeightRecord> history) {

        if (listWeightHistory == null) {
            return;
        }

        ArrayAdapter<WeightRecord> adapter = new ArrayAdapter<WeightRecord>(
                this,
                R.layout.item_weight,
                history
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
                            .inflate(R.layout.item_weight, parent, false);
                }

                WeightRecord record = getItem(position);

                if (record == null) {
                    return view;
                }

                TextView tvDate = view.findViewById(R.id.tvWeightDate);
                TextView tvValue = view.findViewById(R.id.tvWeightValue);
                Button btnDelete = view.findViewById(R.id.btnDeleteWeight);

                if (tvDate != null) {
                    SimpleDateFormat fmt = new SimpleDateFormat(
                            "dd.MM.yyyy HH:mm",
                            Locale.getDefault()
                    );
                    tvDate.setText(fmt.format(new Date(record.getDate())));
                }

                if (tvValue != null) {
                    tvValue.setText(
                            String.format(
                                    Locale.getDefault(),
                                    "%.1f кг",
                                    record.getWeight()
                            )
                    );
                }

                if (btnDelete != null) {
                    btnDelete.setOnClickListener(v -> confirmDelete(record));
                }

                return view;
            }
        };

        listWeightHistory.setAdapter(adapter);
    }

    private void updateGoalProgress(double currentWeight, List<WeightRecord> history) {

        if (progressGoal == null || tvGoalProgress == null) {
            return;
        }

        if (goalWeight > 0 && currentWeight > 0 && !history.isEmpty()) {

            double startWeight = history.get(history.size() - 1).getWeight();

            double total = Math.abs(startWeight - goalWeight);
            double done = Math.abs(startWeight - currentWeight);

            int percent = total > 0
                    ? (int) Math.min(100, done * 100 / total)
                    : 100;

            progressGoal.setProgress(percent);

            tvGoalProgress.setText(
                    String.format(
                            Locale.getDefault(),
                            "Цель: %.1f кг\nСтарт: %.1f кг\nСейчас: %.1f кг\nПрогресс: %d%%",
                            goalWeight,
                            startWeight,
                            currentWeight,
                            percent
                    )
            );

        } else {
            progressGoal.setProgress(0);

            tvGoalProgress.setText(
                    goalWeight > 0
                            ? String.format(
                            Locale.getDefault(),
                            "Цель: %.1f кг\nДобавьте взвешивания",
                            goalWeight
                    )
                            : "Цель по весу не задана. Укажите её в профиле."
            );
        }
    }

    private void confirmDelete(WeightRecord record) {

        if (isGuest()) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Удаление записи")
                .setMessage("Удалить запись веса " + record.getWeight() + " кг?")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    try {
                        db.deleteWeightRecord(record.getId(), login);

                        Toast.makeText(
                                this,
                                "Запись удалена",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadData();

                    } catch (Exception e) {
                        Toast.makeText(
                                this,
                                "Не удалось удалить запись",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private String bmiCategory(double bmi) {
        if (bmi < 18.5) return "недостаток веса";
        if (bmi < 25) return "норма";
        if (bmi < 30) return "избыток веса";
        return "ожирение";
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}