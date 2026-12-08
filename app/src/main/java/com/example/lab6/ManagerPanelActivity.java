package com.example.lab6;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ManagerPanelActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private ListView listUsers;
    private TextView tvUsers;
    private TextView tvRationCount;
    private List<User> users = new ArrayList<>();
    private UserAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manager_panel);

        String role = getSharedPreferences("AppPrefs", MODE_PRIVATE)
                .getString("role", Role.USER.name());

        Role userRole = Role.fromString(role);

        if (userRole != Role.MANAGER && userRole != Role.ADMIN) {
            Toast.makeText(this, "Доступ разрешён только менеджеру или администратору",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        db = new DatabaseHelper(this);

        tvUsers = findViewById(R.id.tvManagerUsers);
        tvRationCount = findViewById(R.id.tvManagerRationCount);
        listUsers = findViewById(R.id.listManagerUsers);

        Button btnBack = findViewById(R.id.btnManagerBack);
        Button btnUsers = findViewById(R.id.btnManagerUsers);
        Button btnAddUser = findViewById(R.id.btnManagerAddUser);
        Button btnHistory = findViewById(R.id.btnManagerHistory);
        Button btnStatistics = findViewById(R.id.btnManagerStatistics);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(ManagerPanelActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        // ЖЕЛЕЗОБЕТОННАЯ КНОПКА "ПОЛЬЗОВАТЕЛИ"
        if (btnUsers != null) {
            btnUsers.setOnClickListener(v -> {
                // Запрашиваем актуальный список прямо из БД
                List<User> currentUsers = db.getAllUsers();
                if (currentUsers.isEmpty()) {
                    Toast.makeText(this, "В базе пока нет пользователей", Toast.LENGTH_SHORT).show();
                    return;
                }

                String[] userNames = new String[currentUsers.size()];
                for (int i = 0; i < currentUsers.size(); i++) {
                    User u = currentUsers.get(i);
                    userNames[i] = u.getName() + " (" + u.getLogin() + ") — " + u.getRole().toRussian();
                }

                new AlertDialog.Builder(this)
                        .setTitle("Все аккаунты (" + currentUsers.size() + ")")
                        .setItems(userNames, (dialog, which) -> showUserActions(currentUsers.get(which)))
                        .setNegativeButton("Закрыть", null)
                        .show();
            });
        }

        if (btnAddUser != null) btnAddUser.setOnClickListener(v -> showAddUserDialog());
        if (btnHistory != null) btnHistory.setOnClickListener(v -> showUserHistoryDialog());
        if (btnStatistics != null) btnStatistics.setOnClickListener(v -> showStatistics());

        loadData();
    }

    private void loadData() {
        if (db == null || listUsers == null) return;

        users = db.getAllUsers();

        if (tvUsers != null) tvUsers.setText("Всего пользователей: " + users.size());
        if (tvRationCount != null) tvRationCount.setText("Записей рациона за сегодня: " + db.getRationCountTodayAllUsers());

        adapter = new UserAdapter();
        listUsers.setAdapter(adapter);

        listUsers.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < users.size()) {
                showUserActions(users.get(position));
            }
        });
    }

    private void showUserActions(User user) {
        String[] actions = {
                "Просмотреть данные",
                "Изменить дневную норму калорий",
                "Посмотреть историю питания"
        };

        new AlertDialog.Builder(this)
                .setTitle(user.getName())
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) showUserInfo(user);
                    else if (which == 1) changeDailyGoal(user);
                    else if (which == 2) showUserHistory(user);
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void showUserInfo(User user) {
        String info = "Имя: " + user.getName() + "\nЛогин: " + user.getLogin() + "\nРоль: " + user.getRole().toRussian() + "\nНорма: " + user.getDailyGoal() + " ккал";
        new AlertDialog.Builder(this).setTitle("Информация").setMessage(info).setPositiveButton("ОК", null).show();
    }

    private void changeDailyGoal(User user) {
        if (user.getRole() == Role.ADMIN) {
            Toast.makeText(this, "Нельзя изменять данные администратора", Toast.LENGTH_SHORT).show();
            return;
        }

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(user.getDailyGoal()));

        new AlertDialog.Builder(this)
                .setTitle("Норма калорий")
                .setMessage("Пользователь: " + user.getName())
                .setView(input)
                .setPositiveButton("Сохранить", (dialog, which) -> {
                    try {
                        int goal = Integer.parseInt(input.getText().toString().trim());
                        if (db.updateUserDailyGoal(user.getLogin(), goal)) {
                            Toast.makeText(this, "Норма изменена", Toast.LENGTH_SHORT).show();
                            loadData();
                        } else {
                            Toast.makeText(this, "Ошибка", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Введите число", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ==================== ДОБАВЛЕНИЕ ПОЛЬЗОВАТЕЛЯ ====================
    private void showAddUserDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(8), dp(20), 0);

        EditText nameInput = createInput("Имя пользователя", InputType.TYPE_CLASS_TEXT);
        EditText loginInput = createInput("Логин", InputType.TYPE_CLASS_TEXT);
        EditText passwordInput = createInput("Пароль", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        // ВОЗВРАЩАЕМ ПОЛЕ ДЛЯ КАЛОРИЙ
        EditText goalInput = createInput("Дневная норма калорий", InputType.TYPE_CLASS_NUMBER);
        goalInput.setText("2000");

        layout.addView(nameInput);
        layout.addView(loginInput);
        layout.addView(passwordInput);

        // Выбор роли
        TextView roleLabel = new TextView(this);
        roleLabel.setText("Роль:");
        roleLabel.setPadding(0, dp(8), 0, dp(4));
        layout.addView(roleLabel);

        RadioGroup roleGroup = new RadioGroup(this);
        roleGroup.setOrientation(RadioGroup.HORIZONTAL);

        RadioButton rbUser = new RadioButton(this);
        rbUser.setText("Пользователь");
        rbUser.setId(View.generateViewId());
        rbUser.setChecked(true);

        RadioButton rbManager = new RadioButton(this);
        rbManager.setText("Менеджер");
        rbManager.setId(View.generateViewId());

        roleGroup.addView(rbUser);
        roleGroup.addView(rbManager);
        layout.addView(roleGroup);

        // Добавляем поле калорий в конец
        layout.addView(goalInput);

        // МАГИЯ: скрываем поле калорий, если выбран "Менеджер"
        roleGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == rbManager.getId()) {
                goalInput.setVisibility(View.GONE);
            } else {
                goalInput.setVisibility(View.VISIBLE);
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Добавление аккаунта")
                .setView(layout)
                .setPositiveButton("Добавить", null)
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String name = nameInput.getText().toString().trim();
                    String login = loginInput.getText().toString().trim();
                    String password = passwordInput.getText().toString().trim();
                    String goalText = goalInput.getText().toString().trim();

                    if (name.isEmpty() || login.isEmpty() || password.isEmpty()) {
                        Toast.makeText(this, "Заполните все текстовые поля", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (password.length() < 4) {
                        passwordInput.setError("Минимум 4 символа");
                        return;
                    }

                    int goal = 2000; // По умолчанию для менеджера

                    // Если выбран пользователь, требуем ввести норму
                    if (rbUser.isChecked()) {
                        if (goalText.isEmpty()) {
                            goalInput.setError("Введите норму");
                            return;
                        }
                        try {
                            goal = Integer.parseInt(goalText);
                        } catch (NumberFormatException e) {
                            goalInput.setError("Ошибка в числе");
                            return;
                        }
                    }

                    boolean success = db.registerUser(name, login, password, goal);

                    if (success) {
                        if (rbManager.isChecked()) {
                            db.updateUserRole(login, Role.MANAGER);
                        }
                        Toast.makeText(this, "Аккаунт успешно добавлен", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadData();
                    } else {
                        Toast.makeText(this, "Такой логин уже существует", Toast.LENGTH_LONG).show();
                    }
                }));

        dialog.show();
    }

    private EditText createInput(String hint, int inputType) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setInputType(inputType);
        editText.setSingleLine(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(8);
        editText.setLayoutParams(params);
        return editText;
    }

    private void showUserHistoryDialog() {
        if (users.isEmpty()) {
            Toast.makeText(this, "Пользователей нет", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[users.size()];
        for (int i = 0; i < users.size(); i++) {
            names[i] = users.get(i).getName() + " (" + users.get(i).getLogin() + ")";
        }

        new AlertDialog.Builder(this)
                .setTitle("Выберите пользователя")
                .setItems(names, (dialog, which) -> showUserHistory(users.get(which)))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void showUserHistory(User user) {
        Cursor cursor = null;
        List<String> records = new ArrayList<>();
        try {
            cursor = db.getReadableDatabase().rawQuery(
                    "SELECT product_name, calories, timestamp FROM ration WHERE user_login=? ORDER BY timestamp DESC LIMIT 100",
                    new String[]{user.getLogin()}
            );
            SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            while (cursor.moveToNext()) {
                records.add(format.format(new Date(cursor.getLong(2))) + "\n" + cursor.getString(0) + " — " + cursor.getInt(1) + " ккал");
            }
        } finally {
            if (cursor != null) cursor.close();
        }

        if (records.isEmpty()) records.add("Записей нет");

        StringBuilder message = new StringBuilder();
        for (String record : records) message.append(record).append("\n\n");

        new AlertDialog.Builder(this)
                .setTitle("История: " + user.getName())
                .setMessage(message.toString())
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private void showStatistics() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long start = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        long end = calendar.getTimeInMillis();

        Cursor cursor = null;
        try {
            cursor = db.getReadableDatabase().rawQuery(
                    "SELECT COUNT(*), COALESCE(SUM(calories), 0), COUNT(DISTINCT user_login) FROM ration WHERE timestamp>=? AND timestamp<?",
                    new String[]{String.valueOf(start), String.valueOf(end)}
            );
            int records = 0, calories = 0, activeUsers = 0;
            if (cursor.moveToFirst()) {
                records = cursor.getInt(0);
                calories = cursor.getInt(1);
                activeUsers = cursor.getInt(2);
            }
            String message = "Всего пользователей: " + db.getUserCount() + "\nАктивных сегодня: " + activeUsers + "\nЗаписей питания: " + records + "\nСъедено калорий: " + calories + " ккал";
            new AlertDialog.Builder(this).setTitle("Статистика").setMessage(message).setPositiveButton("Закрыть", null).show();
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private class UserAdapter extends ArrayAdapter<User> {
        UserAdapter() { super(ManagerPanelActivity.this, R.layout.item_user, users); }

        @NonNull @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ManagerPanelActivity.this).inflate(R.layout.item_user, parent, false);
            }
            User user = users.get(position);

            TextView name = convertView.findViewById(R.id.tvUserName);
            TextView login = convertView.findViewById(R.id.tvUserLogin);
            TextView role = convertView.findViewById(R.id.tvUserRole);
            TextView details = convertView.findViewById(R.id.tvUserDetails);
            Button changeRole = convertView.findViewById(R.id.btnChangeRole);
            Button deleteUser = convertView.findViewById(R.id.btnDeleteUser);

            if (name != null) name.setText(user.getName());
            if (login != null) login.setText("Логин: " + user.getLogin());
            if (role != null) role.setText("Роль: " + user.getRole().toRussian());

            if (details != null) {
                String info = "Норма: " + user.getDailyGoal() + " ккал";
                if (user.getWeight() > 0) info += " | Вес: " + user.getWeight() + " кг";
                details.setText(info);
            }

            if (changeRole != null) changeRole.setVisibility(View.GONE);
            if (deleteUser != null) deleteUser.setVisibility(View.GONE);

            return convertView;
        }
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}