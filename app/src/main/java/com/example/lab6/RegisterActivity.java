package com.example.lab6;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private DatabaseHelper db;

    private EditText etName;
    private EditText etLogin;
    private EditText etPass;
    private EditText etGoal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        etName = findViewById(R.id.etRegName);
        etLogin = findViewById(R.id.etRegLogin);
        etPass = findViewById(R.id.etRegPass);
        etGoal = findViewById(R.id.etRegGoal);

        Button btnSubmit = findViewById(R.id.btnRegisterSubmit);
        if (btnSubmit != null) {
            btnSubmit.setOnClickListener(v -> registerUser());
        }

        Button btnBack = findViewById(R.id.btnBackLogin);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }
    }

    private void registerUser() {

        if (etName == null || etLogin == null || etPass == null || etGoal == null) {
            Toast.makeText(this, "Ошибка формы регистрации", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = etName.getText().toString().trim();
        String login = etLogin.getText().toString().trim();
        String password = etPass.getText().toString();
        String goalText = etGoal.getText().toString().trim();

        if (name.isEmpty() || login.isEmpty() ||
                password.trim().isEmpty() || goalText.isEmpty()) {

            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
            return;
        }

        if (name.length() < 2) {
            etName.setError("Введите имя минимум из 2 символов");
            etName.requestFocus();
            return;
        }

        if (login.length() < 3) {
            etLogin.setError("Логин должен содержать минимум 3 символа");
            etLogin.requestFocus();
            return;
        }

        if (password.length() < 4) {
            etPass.setError("Пароль должен содержать минимум 4 символа");
            etPass.requestFocus();
            return;
        }

        int goal;

        try {
            goal = Integer.parseInt(goalText);
        } catch (NumberFormatException e) {
            etGoal.setError("Введите целое число");
            etGoal.requestFocus();
            return;
        }

        if (goal < 800 || goal > 10000) {
            etGoal.setError("Допустимый диапазон: 800–10000 ккал");
            etGoal.requestFocus();
            return;
        }

        try {
            boolean registered = db.registerUser(name, login, password, goal);

            if (registered) {

                Toast.makeText(
                        this,
                        "Аккаунт успешно создан! Теперь войдите.",
                        Toast.LENGTH_LONG
                ).show();

                Intent intent = new Intent(this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();

            } else {
                Toast.makeText(
                        this,
                        "Такой логин уже занят",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Ошибка регистрации. Попробуйте ещё раз.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}