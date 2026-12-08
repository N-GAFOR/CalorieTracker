package com.example.lab6;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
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
import java.util.Locale;

public class AdminPanelActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private ListView listUsers;
    private TextView tvFilterTitle; // Будем показывать, кого сейчас смотрим
    private String currentLogin;
    private List<User> allUsers = new ArrayList<>();
    private String currentFilter = "ALL"; // ALL, USERS, STAFF
    private Button btnAll, btnUsers, btnStaff;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_panel);

        db = new DatabaseHelper(this);

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        currentLogin = prefs.getString("user_login", "guest");

        listUsers = findViewById(R.id.listUsers);

        // Эту строку нужно добавить в activity_admin_panel.xml (см. ниже)
        tvFilterTitle = findViewById(R.id.tvFilterTitle);

        btnAll = findViewById(R.id.btnFilterAll);
        btnUsers = findViewById(R.id.btnFilterUsers);
        btnStaff = findViewById(R.id.btnFilterStaff);

        Button btnBack = findViewById(R.id.btnAdminBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(AdminPanelActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        // Настраиваем кнопки фильтра
        if (btnAll != null) {
            btnAll.setOnClickListener(v -> {
                currentFilter = "ALL";
                loadData();
            });
        }
        if (btnUsers != null) {
            btnUsers.setOnClickListener(v -> {
                currentFilter = "USERS";
                loadData();
            });
        }
        if (btnStaff != null) {
            btnStaff.setOnClickListener(v -> {
                currentFilter = "STAFF";
                loadData();
            });
        }

        loadData();
    }

    private void loadData() {
        if (listUsers == null || db == null) {
            Toast.makeText(this, "Ошибка загрузки списка", Toast.LENGTH_SHORT).show();
            return;
        }

        allUsers = db.getAllUsers();

        // Визуально выделяем активную кнопку
        if (btnAll != null) btnAll.setAlpha(currentFilter.equals("ALL") ? 1.0f : 0.5f);
        if (btnUsers != null) btnUsers.setAlpha(currentFilter.equals("USERS") ? 1.0f : 0.5f);
        if (btnStaff != null) btnStaff.setAlpha(currentFilter.equals("STAFF") ? 1.0f : 0.5f);

        List<User> filteredUsers = new ArrayList<>();
        for (User u : allUsers) {
            if (currentFilter.equals("USERS")) {
                if (u.getRole() == Role.USER) filteredUsers.add(u);
            } else if (currentFilter.equals("STAFF")) {
                if (u.getRole() == Role.MANAGER || u.getRole() == Role.ADMIN) filteredUsers.add(u);
            } else {
                filteredUsers.add(u);
            }
        }

        // Показываем заголовок с количеством
        if (tvFilterTitle != null) {
            if (currentFilter.equals("USERS")) tvFilterTitle.setText("Обычные пользователи (" + filteredUsers.size() + ")");
            else if (currentFilter.equals("STAFF")) tvFilterTitle.setText("Сотрудники (" + filteredUsers.size() + ")");
            else tvFilterTitle.setText("Всего аккаунтов (" + filteredUsers.size() + ")");
        }

        ArrayAdapter<User> adapter = new ArrayAdapter<User>(
                this,
                R.layout.item_user,
                filteredUsers
        ) {
            @SuppressLint("SetTextI18n")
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
                            .inflate(R.layout.item_user, parent, false);
                }

                User user = getItem(position);

                if (user != null) {
                    TextView tvName = view.findViewById(R.id.tvUserName);
                    TextView tvLogin = view.findViewById(R.id.tvUserLogin);
                    TextView tvRole = view.findViewById(R.id.tvUserRole);
                    TextView tvDetails = view.findViewById(R.id.tvUserDetails);

                    Button btnChangeRole = view.findViewById(R.id.btnChangeRole);
                    Button btnDelete = view.findViewById(R.id.btnDeleteUser);

                    if (tvName != null) tvName.setText(user.getName());
                    if (tvLogin != null) tvLogin.setText("Логин: " + user.getLogin());
                    if (tvRole != null) tvRole.setText("Роль: " + user.getRole().toRussian());

                    if (tvDetails != null) {
                        tvDetails.setText(
                                "Вес: " + (user.getWeight() > 0 ? user.getWeight() + " кг" : "—")
                                        + " / ИМТ: " + (user.getBmi() > 0 ? String.format(Locale.US, "%.1f", user.getBmi()) : "—")
                        );
                    }

                    if (btnChangeRole != null) {
                        btnChangeRole.setOnClickListener(v -> showRoleDialog(user));
                    }

                    if (btnDelete != null) {
                        btnDelete.setOnClickListener(v -> confirmDelete(user));
                        btnDelete.setEnabled(!user.getLogin().equals(currentLogin));
                    }
                }

                return view;
            }
        };

        listUsers.setAdapter(adapter);
    }

    private void showRoleDialog(User user) {
        Role[] roles = {Role.USER, Role.MANAGER};
        String[] names = {"Пользователь", "Менеджер"};

        new AlertDialog.Builder(this)
                .setTitle("Выберите роль для " + user.getLogin())
                .setItems(names, (dialog, which) -> {
                    boolean success = db.updateUserRole(user.getLogin(), roles[which]);
                    Toast.makeText(
                            this,
                            success ? "Роль изменена: " + names[which] : "Не удалось изменить роль",
                            Toast.LENGTH_SHORT
                    ).show();
                    loadData();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void confirmDelete(User user) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить пользователя?")
                .setMessage("Пользователь " + user.getLogin() + " и все его записи будут удалены.")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    boolean success = db.deleteUser(user.getLogin());
                    Toast.makeText(
                            this,
                            success ? "Пользователь удалён" : "Не удалось удалить пользователя",
                            Toast.LENGTH_SHORT
                    ).show();
                    loadData();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}