package com.example.lab6;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class LoginActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etLogin, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        boolean darkMode = prefs.getBoolean("dark_mode", false);

        AppCompatDelegate.setDefaultNightMode(
                darkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        // Авто-вход: если сессия уже есть — сразу в главное меню
        if (prefs.contains("user_login")) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        db = new DatabaseHelper(this);

        etLogin = findViewById(R.id.etLogin);
        etPassword = findViewById(R.id.etPassword);

        findViewById(R.id.btnLogin).setOnClickListener(v -> {

            String login = etLogin.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();

            if (login.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
                return;
            }

            Cursor c = db.loginUser(login, pass);

            if (c != null) {
                try {
                    if (c.moveToFirst()) {

                        String name = c.getString(
                                c.getColumnIndexOrThrow("name")
                        );

                        int goal = c.getInt(
                                c.getColumnIndexOrThrow("daily_goal")
                        );

                        String role = c.getString(
                                c.getColumnIndexOrThrow("role")
                        );

                        saveSession(login, name, goal, role);

                    } else {
                        Toast.makeText(
                                this,
                                "Неверный логин или пароль",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                } finally {
                    c.close();
                }
            } else {
                Toast.makeText(
                        this,
                        "Ошибка авторизации",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        findViewById(R.id.btnGoRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );

        findViewById(R.id.btnGuest).setOnClickListener(v ->
                saveSession(
                        "guest",
                        "Спортсмен (Гость)",
                        2200,
                        Role.USER.name()
                )
        );
    }

    private void saveSession(String login, String name, int goal, String role) {

        getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .edit()
                .putString("user_login", login)
                .putString("user_name", name)
                .putInt("daily_goal", goal)
                .putString("role", role)
                .apply();

        // После входа всегда открываем главное меню.
        // Панели админа/менеджера открываются кнопками внутри MainActivity по роли.
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
            db = null;
        }
        super.onDestroy();
    }
}