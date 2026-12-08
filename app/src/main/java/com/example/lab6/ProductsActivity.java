package com.example.lab6;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class ProductsActivity extends AppCompatActivity {

    private DatabaseHelper db;

    private GridView gridProducts;
    private EditText etSearch;
    private Button btnAddCustom;

    private String selectedCategory = "Все продукты";
    private String userLogin;

    private boolean canManage = false;

    private final String[] categories = {
            "Мясо и птица",
            "Рыба и морепродукты",
            "Фрукты",
            "Овощи",
            "Еда и гарниры",
            "Молочные продукты",
            "Сладости"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_products);

        db = new DatabaseHelper(this);

        gridProducts = findViewById(R.id.gridProducts);
        etSearch = findViewById(R.id.etSearch);
        btnAddCustom = findViewById(R.id.btnAddCustom);

        View btnBack = findViewById(R.id.btnBack);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                Intent intent = new Intent(ProductsActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            });
        }

        setupRole();
        setupCategories();
        setupSearch();

        loadList();
    }

    private void setupRole() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);

        userLogin = prefs.getString("user_login", "guest");
        String roleStr = prefs.getString("role", Role.USER.name());
        Role currentRole = Role.fromString(roleStr);

        canManage = !isGuest() &&
                (currentRole == Role.ADMIN || currentRole == Role.MANAGER);

        if (btnAddCustom != null) {
            btnAddCustom.setVisibility(canManage ? View.VISIBLE : View.GONE);
            btnAddCustom.setOnClickListener(v -> {
                if (canManage) {
                    showAddProductDialog();
                }
            });
        }
    }

    private boolean isGuest() {
        return userLogin == null ||
                userLogin.trim().isEmpty() ||
                userLogin.equals("guest");
    }

    private void setupCategories() {
        RadioGroup radioGroup = findViewById(R.id.chipGroupCategories);

        if (radioGroup == null) {
            return;
        }

        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {

            if (checkedId == R.id.chipAll) {
                selectedCategory = "Все продукты";
            } else if (checkedId == R.id.chipMeat) {
                selectedCategory = "Мясо и птица";
            } else if (checkedId == R.id.chipFish) {
                selectedCategory = "Рыба и морепродукты";
            } else if (checkedId == R.id.chipFruits) {
                selectedCategory = "Фрукты";
            } else if (checkedId == R.id.chipVeggies) {
                selectedCategory = "Овощи";
            } else if (checkedId == R.id.chipMeals) {
                selectedCategory = "Еда и гарниры";
            } else if (checkedId == R.id.chipDairy) {
                selectedCategory = "Молочные продукты";
            } else if (checkedId == R.id.chipSweets) {
                selectedCategory = "Сладости";
            }

            loadList();
        });
    }

    private void setupSearch() {
        if (etSearch == null) {
            return;
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadList() {
        if (db == null || gridProducts == null || etSearch == null) {
            return;
        }

        try {
            List<Product> products = db.getProducts(
                    selectedCategory,
                    etSearch.getText().toString().trim()
            );

            ArrayAdapter<Product> adapter = new ArrayAdapter<Product>(
                    this,
                    R.layout.item_product,
                    products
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
                                .inflate(R.layout.item_product, parent, false);
                    }

                    Product product = getItem(position);

                    if (product == null) {
                        return view;
                    }

                    TextView tvName = view.findViewById(R.id.tvProdName);
                    TextView tvInfo = view.findViewById(R.id.tvProdInfo);
                    TextView tvEmoji = view.findViewById(R.id.tvProdEmoji);
                    Button btnAdd = view.findViewById(R.id.btnAddProd);
                    Button btnDelete = view.findViewById(R.id.btnDeleteProd);

                    if (tvName != null) {
                        tvName.setText(product.getName());
                    }

                    if (tvInfo != null) {
                        tvInfo.setText(product.getCalories() + " ккал");
                    }

                    if (tvEmoji != null) {
                        tvEmoji.setText(getProductEmoji(product.getName()));
                    }

                    if (btnAdd != null) {
                        btnAdd.setOnClickListener(v -> {
                            if (isGuest()) {
                                showLoginMessage();
                                return;
                            }

                            try {
                                db.addToRation(
                                        userLogin,
                                        product.getName(),
                                        product.getCalories()
                                );

                                Toast.makeText(
                                        ProductsActivity.this,
                                        "Добавлено: " + product.getName(),
                                        Toast.LENGTH_SHORT
                                ).show();

                            } catch (Exception e) {
                                Toast.makeText(
                                        ProductsActivity.this,
                                        "Не удалось добавить продукт",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                        });
                    }

                    if (btnDelete != null) {
                        btnDelete.setVisibility(canManage ? View.VISIBLE : View.GONE);
                        btnDelete.setOnClickListener(v -> {
                            if (canManage) {
                                confirmDeleteProduct(product);
                            }
                        });
                    }

                    return view;
                }
            };

            gridProducts.setAdapter(adapter);

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Ошибка загрузки каталога продуктов",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private String getProductEmoji(String name) {
        if (name == null) {
            return "🍽️";
        }

        String productName = name.toLowerCase().trim();

        if (productName.contains("яблок")) return "🍎";
        if (productName.contains("банан")) return "🍌";
        if (productName.contains("апельсин") || productName.contains("мандарин")) return "🍊";
        if (productName.contains("арбуз")) return "🍉";
        if (productName.contains("виноград")) return "🍇";
        if (productName.contains("клубник")) return "🍓";
        if (productName.contains("груш")) return "🍐";
        if (productName.contains("персик")) return "🍑";
        if (productName.contains("киви")) return "🥝";
        if (productName.contains("лимон")) return "🍋";

        if (productName.contains("куриц") || productName.contains("индейк")) return "🍗";

        if (productName.contains("говядин") ||
                productName.contains("свинин") ||
                productName.contains("мясо")) return "🥩";

        if (productName.contains("рыб") ||
                productName.contains("лосос") ||
                productName.contains("форел") ||
                productName.contains("треск") ||
                productName.contains("скумбри") ||
                productName.contains("карп") ||
                productName.contains("щук") ||
                productName.contains("окун") ||
                productName.contains("сом") ||
                productName.contains("горбуш") ||
                productName.contains("мойв")) return "🐟";

        if (productName.contains("кревет") ||
                productName.contains("краб") ||
                productName.contains("мид")) return "🦐";

        if (productName.contains("сыр")) return "🧀";
        if (productName.contains("молок")) return "🥛";
        if (productName.contains("йогурт") || productName.contains("творог")) return "🥣";

        if (productName.contains("хлеб") || productName.contains("булк")) return "🍞";
        if (productName.contains("шоколад")) return "🍫";
        if (productName.contains("морожен")) return "🍦";

        if (productName.contains("торт") ||
                productName.contains("пирож") ||
                productName.contains("кекс")) return "🍰";

        if (productName.contains("картофел") || productName.contains("картош")) return "🥔";
        if (productName.contains("помидор") || productName.contains("томат")) return "🍅";
        if (productName.contains("огур")) return "🥒";
        if (productName.contains("морков")) return "🥕";
        if (productName.contains("капуст")) return "🥬";
        if (productName.contains("перец")) return "🫑";
        if (productName.contains("лук")) return "🧅";

        if (productName.contains("суп") || productName.contains("борщ")) return "🍲";
        if (productName.contains("рис")) return "🍚";

        if (productName.contains("макарон") || productName.contains("спагетти")) return "🍝";
        if (productName.contains("яйц") || productName.contains("омлет")) return "🥚";

        return "🍽️";
    }

    private void confirmDeleteProduct(Product product) {
        new AlertDialog.Builder(this)
                .setTitle("Удалить продукт?")
                .setMessage("Вы действительно хотите удалить «"
                        + product.getName() + "» из каталога?")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    try {
                        db.deleteProduct(product.getId());

                        Toast.makeText(
                                this,
                                "Продукт удалён",
                                Toast.LENGTH_SHORT
                        ).show();

                        loadList();

                    } catch (Exception e) {
                        Toast.makeText(
                                this,
                                "Не удалось удалить продукт",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private EditText createInput(LinearLayout layout, String hint, int inputType) {
        EditText editText = new EditText(this);

        editText.setHint(hint);
        editText.setInputType(inputType);
        editText.setSingleLine(true);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(8);

        layout.addView(editText, params);

        return editText;
    }

    private void showAddProductDialog() {
        if (!canManage) {
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(8), dp(20), 0);

        EditText etName = createInput(layout, "Название продукта", InputType.TYPE_CLASS_TEXT);
        EditText etCalories = createInput(layout, "Калории (ккал)", InputType.TYPE_CLASS_NUMBER);

        int decimalInput = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

        EditText etProtein = createInput(layout, "Белки (г)", decimalInput);
        EditText etFat = createInput(layout, "Жиры (г)", decimalInput);
        EditText etCarbs = createInput(layout, "Углеводы (г)", decimalInput);

        Spinner spinner = new Spinner(this);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(categoryAdapter);

        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        spinnerParams.topMargin = dp(8);

        layout.addView(spinner, spinnerParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Добавление продукта")
                .setView(layout)
                .setPositiveButton("Сохранить", null)
                .setNegativeButton("Отмена", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            saveButton.setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String caloriesText = etCalories.getText().toString().trim();
                String proteinText = etProtein.getText().toString().trim();
                String fatText = etFat.getText().toString().trim();
                String carbsText = etCarbs.getText().toString().trim();

                if (name.isEmpty()) {
                    etName.setError("Введите название");
                    etName.requestFocus();
                    return;
                }

                if (caloriesText.isEmpty()) {
                    etCalories.setError("Введите калории");
                    etCalories.requestFocus();
                    return;
                }

                try {
                    int calories = Integer.parseInt(caloriesText);

                    double protein = parseMacro(proteinText);
                    double fat = parseMacro(fatText);
                    double carbs = parseMacro(carbsText);

                    if (calories < 0 || calories > 10000) {
                        etCalories.setError("Допустимо от 0 до 10000 ккал");
                        return;
                    }

                    if (protein < 0 || fat < 0 || carbs < 0) {
                        Toast.makeText(
                                this,
                                "Значения БЖУ не могут быть отрицательными",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    db.addCustomProduct(
                            name,
                            spinner.getSelectedItem().toString(),
                            calories,
                            protein,
                            fat,
                            carbs
                    );

                    Toast.makeText(
                            this,
                            "Продукт успешно добавлен",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    loadList();

                } catch (NumberFormatException e) {
                    Toast.makeText(
                            this,
                            "Проверьте правильность введённых чисел",
                            Toast.LENGTH_SHORT
                    ).show();

                } catch (Exception e) {
                    Toast.makeText(
                            this,
                            "Не удалось добавить продукт",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });
        });

        dialog.show();
    }

    private double parseMacro(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0;
        }

        return Double.parseDouble(value.trim().replace(',', '.'));
    }

    private void showLoginMessage() {
        Toast.makeText(
                this,
                "Войдите в аккаунт, чтобы добавлять продукты в рацион",
                Toast.LENGTH_SHORT
        ).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        db = null;
        super.onDestroy();
    }
}