package com.example.lab6;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "CalorieSport.db";
    private static final int DATABASE_VERSION = 4;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, login TEXT UNIQUE, password TEXT, daily_goal INTEGER, " +
                "role TEXT DEFAULT 'USER', weight REAL DEFAULT 0, height REAL DEFAULT 0, " +
                "goal_weight REAL DEFAULT 0, created_at LONG DEFAULT 0)");

        db.execSQL("CREATE TABLE products (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, category TEXT, calories INTEGER, protein REAL, fat REAL, carbs REAL)");
        db.execSQL("CREATE TABLE ration (id INTEGER PRIMARY KEY AUTOINCREMENT, user_login TEXT, product_name TEXT, calories INTEGER, timestamp LONG)");
        db.execSQL("CREATE TABLE weight_history (id INTEGER PRIMARY KEY AUTOINCREMENT, user_login TEXT, weight REAL, date LONG)");
        db.execSQL("CREATE TABLE activity_log (id INTEGER PRIMARY KEY AUTOINCREMENT, user_login TEXT, action_name TEXT, timestamp LONG)");

        seedProducts(db);
        seedAdmin(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            seedProducts(db);
        }
        if (oldVersion < 4) {
            safeAddColumn(db, "role", "TEXT DEFAULT 'USER'");
            safeAddColumn(db, "weight", "REAL DEFAULT 0");
            safeAddColumn(db, "height", "REAL DEFAULT 0");
            safeAddColumn(db, "goal_weight", "REAL DEFAULT 0");
            safeAddColumn(db, "created_at", "LONG DEFAULT 0");

            db.execSQL("CREATE TABLE IF NOT EXISTS weight_history (id INTEGER PRIMARY KEY AUTOINCREMENT, user_login TEXT, weight REAL, date LONG)");
            db.execSQL("CREATE TABLE IF NOT EXISTS activity_log (id INTEGER PRIMARY KEY AUTOINCREMENT, user_login TEXT, action_name TEXT, timestamp LONG)");

            seedAdmin(db);
        }
    }

    private void safeAddColumn(SQLiteDatabase db, String column, String type) {
        try {
            db.execSQL("ALTER TABLE " + "users" + " ADD COLUMN " + column + " " + type);
        } catch (Exception e) {
            Log.w(TAG, "Колонка уже есть: " + "users" + "." + column);
        }
    }

    private void seedAdmin(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT id FROM users WHERE login=?", new String[]{"admin"});
        boolean exists = c.moveToFirst();
        c.close();
        if (!exists) {
            ContentValues cv = new ContentValues();
            cv.put("name", "Администратор");
            cv.put("login", "admin");
            cv.put("password", "admin123");
            cv.put("daily_goal", 2500);
            cv.put("role", Role.ADMIN.name());
            cv.put("created_at", System.currentTimeMillis());
            db.insert("users", null, cv);
        }
    }

    // ==================== РЕГИСТРАЦИЯ / ВХОД ====================

    public boolean registerUser(String name, String login, String password, int goal) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("login", login);
        cv.put("password", password);
        cv.put("daily_goal", goal);
        cv.put("role", Role.USER.name());
        cv.put("created_at", System.currentTimeMillis());
        return db.insert("users", null, cv) != -1;
    }

    public Cursor loginUser(String login, String password) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE login=? AND password=?",
                new String[]{login, password});
    }

    public Cursor getUserByLogin(String login) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM users WHERE login=?", new String[]{login});
    }

    public void updateProfile(String login, String newName, int newGoal) {
        ContentValues cv = new ContentValues();
        cv.put("name", newName);
        cv.put("daily_goal", newGoal);
        getWritableDatabase().update("users", cv, "login=?", new String[]{login});
    }

    public void updateBodyParams(String login, double weight, double height, double goalWeight) {
        ContentValues cv = new ContentValues();
        cv.put("weight", weight);
        cv.put("height", height);
        cv.put("goal_weight", goalWeight);
        getWritableDatabase().update("users", cv, "login=?", new String[]{login});
    }

    // ==================== ПРОГРЕСС ПОХУДЕНИЯ ====================

    public void addWeightRecord(String login, double weight) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_login", login);
        cv.put("weight", weight);
        cv.put("date", System.currentTimeMillis());
        db.insert("weight_history", null, cv);

        ContentValues u = new ContentValues();
        u.put("weight", weight);
        db.update("users", u, "login=?", new String[]{login});

        logActivity(login, "WEIGHT_ADDED:" + weight);
    }


    public List<WeightRecord> getWeightHistory(String login) {
        List<WeightRecord> list = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, user_login, weight, date FROM weight_history " +
                        "WHERE user_login=? ORDER BY date DESC",
                new String[]{login}
        );

        try {
            while (c.moveToNext()) {
                list.add(new WeightRecord(
                        c.getInt(0),
                        c.getDouble(2),
                        c.getLong(3)
                ));
            }
        } finally {
            c.close();
        }

        return list;
    }


    public void deleteWeightRecord(int id, String login) {
        getWritableDatabase().delete("weight_history", "id=? AND user_login=?",
                new String[]{String.valueOf(id), login});
    }

    // ==================== АДМИН / МЕНЕДЖЕР ====================
    public boolean updateUserDailyGoal(String login, int goal) {
        if (login == null || login.trim().isEmpty() || goal < 500 || goal > 10000) {
            return false;
        }

        ContentValues cv = new ContentValues();
        cv.put("daily_goal", goal);

        int rows = getWritableDatabase().update(
                "users",
                cv,
                "login=? AND role!='ADMIN'",
                new String[]{login}
        );

        if (rows > 0) {
            logActivity(login, "DAILY_GOAL_CHANGED:" + goal);
            return true;
        }

        return false;
    }

    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, login, role, daily_goal, weight, height, goal_weight, created_at " +
                        "FROM users ORDER BY created_at DESC", null);
        while (c.moveToNext()) {
            list.add(new User(c.getInt(0), c.getString(1), c.getString(2),
                    Role.fromString(c.getString(3)), c.getInt(4), c.getDouble(5),
                    c.getDouble(6), c.getDouble(7), c.getLong(8)));
        }
        c.close();
        return list;
    }

    public int getUserCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM users", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public int getRationCountTodayAllUsers() {
        long[] b = getDayBounds();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM ration WHERE timestamp>=? AND timestamp<?",
                new String[]{String.valueOf(b[0]), String.valueOf(b[1])});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public boolean updateUserRole(String login, Role role) {
        if (login == null || login.trim().isEmpty() || role == null) {
            return false;
        }

        if (role == Role.ADMIN) {
            return false;
        }

        ContentValues cv = new ContentValues();
        cv.put("role", role.name());

        int rows = getWritableDatabase().update(
                "users",
                cv,
                "login=? AND role!='ADMIN'",
                new String[]{login}
        );

        if (rows > 0) {
            logActivity(login, "ROLE_CHANGED:" + role.name());
            return true;
        }

        return false;
    }

    public boolean deleteUser(String login) {
        if (login == null || login.trim().isEmpty() || login.equals("admin")) {
            return false;
        }

        SQLiteDatabase database = getWritableDatabase();

        database.beginTransaction();

        try {
            Cursor cursor = database.rawQuery(
                    "SELECT role FROM users WHERE login=?",
                    new String[]{login}
            );

            boolean isAdmin = false;

            try {
                if (cursor.moveToFirst()) {
                    isAdmin = Role.fromString(cursor.getString(0)) == Role.ADMIN;
                } else {
                    return false;
                }
            } finally {
                cursor.close();
            }

            if (isAdmin) {
                return false;
            }

            ContentValues log = new ContentValues();
            log.put("user_login", login);
            log.put("action_name", "USER_DELETED");
            log.put("timestamp", System.currentTimeMillis());
            database.insert("activity_log", null, log);

            database.delete("ration", "user_login=?", new String[]{login});
            database.delete("weight_history", "user_login=?", new String[]{login});

            int rows = database.delete(
                    "users",
                    "login=? AND role!='ADMIN'",
                    new String[]{login}
            );

            if (rows > 0) {
                database.setTransactionSuccessful();
                return true;
            }

            return false;

        } finally {
            database.endTransaction
                    ();
        }
    }

    // ==================== ЛОГИ ====================

    public void logActivity(String login, String action) {
        ContentValues cv = new ContentValues();
        cv.put("user_login", login);
        cv.put("action_name", action); // <-- ИСПРАВИТЬ ЗДЕСЬ (было "action")
        cv.put("timestamp", System.currentTimeMillis());
        getWritableDatabase().insert("activity_log", null, cv);
    }

    private long[] getDayBounds() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long start = cal.getTimeInMillis();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        return new long[]{start, cal.getTimeInMillis()};
    }
    public List<Product> getProducts(String category, String query) {
        List<Product> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String sql = "SELECT * FROM products WHERE 1=1";
        List<String> args = new ArrayList<>();

        if (category != null && !category.equals("Все продукты")) {
            sql += " AND category=?";
            args.add(category);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql += " AND name LIKE ?";
            args.add("%" + query.trim() + "%");
        }
        sql += " ORDER BY name ASC";

        Cursor c = db.rawQuery(sql, args.toArray(new String[0]));
        while (c.moveToNext()) {
            list.add(new Product(c.getInt(0), c.getString(1), c.getString(2),
                    c.getInt(3), c.getDouble(4), c.getDouble(5), c.getDouble(6)));
        }
        c.close();
        return list;
    }

    public void addCustomProduct(String name, String category, int calories,
                                 double p, double f, double c) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("category", category);
        cv.put("calories", calories);
        cv.put("protein", p);
        cv.put("fat", f);
        cv.put("carbs", c);
        getWritableDatabase().insert("products", null, cv);

    }
    public void deleteProduct(int productId) {
        getWritableDatabase().delete("products", "id=?", new String[]{String.valueOf(productId)});
    }
    // ==================== РАЦИОН ====================

    public void addToRation(String userLogin, String productName, int calories) {
        ContentValues cv = new ContentValues();
        cv.put("user_login", userLogin);
        cv.put("product_name", productName);
        cv.put("calories", calories);
        cv.put("timestamp", System.currentTimeMillis());
        getWritableDatabase().insert("ration", null, cv);
    }

    public Cursor getRation(String userLogin) {
        long[] b = getDayBounds();
        return getReadableDatabase().rawQuery(
                "SELECT id, product_name, calories FROM ration " +
                        "WHERE user_login=? AND timestamp>=? AND timestamp<? ORDER BY id DESC",
                new String[]{userLogin, String.valueOf(b[0]), String.valueOf(b[1])});
    }

    public void deleteRationItem(int id, String userLogin) {
        getWritableDatabase().delete("ration", "id=? AND user_login=?",
                new String[]{String.valueOf(id), userLogin});
    }

    public void clearRation(String userLogin) {
        long[] b = getDayBounds();
        getWritableDatabase().delete("ration", "user_login=? AND timestamp>=? AND timestamp<?",
                new String[]{userLogin, String.valueOf(b[0]), String.valueOf(b[1])});
    }

    private void seedProducts(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            addCategory(db, "Рыба и морепродукты", new String[]{
                    "Форель|148|20.5|6.6|0",
                    "Скумбрия|262|18.0|21.0|0",
                    "Карп|127|17.8|5.6|0",
                    "Мойва|157|13.4|11.5|0",
                    "Щука|84|18.4|1.1|0",
                    "Окунь речной|82|18.5|0.9|0",
                    "Сом|115|17.2|5.1|0",
                    "Сельдь|217|19.8|15.4|0",
                    "Горбуша|140|20.5|6.5|0",
                    "Килька|137|17.1|7.6|0",
                    "Лосось|208|20.0|13.0|0",
                    "Треска|82|18.0|0.7|0",
                    "Минтай|72|15.9|0.9|0",
                    "Тунец|144|23.3|4.9|0",
                    "Камбала|83|16.5|1.8|0",
                    "Палтус|196|14.0|16.0|0",
                    "Судак|84|18.4|1.1|0",
                    "Навага|73|16.1|1.0|0",
                    "Хек|86|16.6|2.2|0",
                    "Сазан|97|18.2|2.7|0",
                    "Лещ|105|17.1|4.4|0",
                    "Линь|40|7.0|1.8|0",
                    "Ставрида|114|18.5|4.5|0",
                    "Сайра|205|19.0|14.0|0",
                    "Сардина|208|20.0|11.5|0",
                    "Анчоусы|131|20.4|4.8|0",
                    "Печень трески|613|4.2|65.7|1.2",
                    "Икра лососевая|250|31.0|13.0|0",
                    "Икра минтая|131|28.0|1.9|0",
                    "Икра сельди|222|31.0|10.0|0",
                    "Креветки|99|24.0|0.3|0.2",
                    "Кальмары|92|18.0|1.0|3.0",
                    "Мидии|77|11.5|2.0|3.3",
                    "Осьминог|82|15.0|1.0|2.0",
                    "Морской гребешок|88|17.0|1.0|2.0",
                    "Устрицы|72|9.0|2.0|4.0",
                    "Крабовое мясо|90|18.0|1.0|0",
                    "Крабовые палочки|95|7.5|0.5|15.0",
                    "Рапаны|77|16.0|1.0|0",
                    "Морская капуста|49|0.8|5.1|9.6",
                    "Рыбные котлеты|180|15.0|9.0|10.0",
                    "Рыбные тефтели|150|14.0|7.0|8.0",
                    "Рыба жареная|220|20.0|13.0|5.0",
                    "Рыба запечённая|160|20.0|8.0|0",
                    "Рыба отварная|120|19.0|4.0|0",
                    "Сёмга слабосолёная|202|22.0|12.0|0",
                    "Филе дорадо|96|18.0|2.0|0",
                    "Морской окунь|79|15.3|1.5|0",
                    "Белый амур|134|18.6|5.3|0",
                    "Толстолобик|86|19.0|0.9|0"
            });

            addCategory(db, "Мясо и птица", new String[]{
                    "Куриная грудка|165|31.0|3.6|0",
                    "Куриное бедро|209|26.0|10.9|0",
                    "Куриная голень|172|28.0|5.7|0",
                    "Куриные крылья|203|30.0|8.1|0",
                    "Куриное филе|110|23.0|1.5|0",
                    "Индейка филе|144|29.0|2.0|0",
                    "Индейка бедро|170|20.0|9.0|0",
                    "Утка|337|16.0|28.0|0",
                    "Гусь|364|16.0|33.0|0",
                    "Перепелка|230|18.0|17.0|0",
                    "Говядина постная|158|26.0|6.0|0",
                    "Говядина жирная|250|26.0|17.0|0",
                    "Говядина отварная|250|26.0|15.0|0",
                    "Телятина|172|24.0|8.0|0",
                    "Свинина постная|242|27.0|14.0|0",
                    "Свинина шея|343|13.0|32.0|0",
                    "Свинина вырезка|142|21.0|6.0|0",
                    "Баранина|294|25.0|21.0|0",
                    "Кролик|183|21.0|11.0|0",
                    "Конина|167|19.5|9.9|0",
                    "Оленина|155|22.0|7.0|0",
                    "Фарш говяжий|254|17.0|20.0|0",
                    "Фарш свиной|263|17.0|21.0|0",
                    "Фарш куриный|143|17.0|8.0|0",
                    "Фарш индейки|150|20.0|8.0|0",
                    "Печень говяжья|127|17.9|3.7|5.3",
                    "Печень куриная|137|20.4|5.9|0.7",
                    "Сердце куриное|153|15.8|10.3|0.8",
                    "Желудки куриные|114|18.2|4.2|0.6",
                    "Язык говяжий|224|16.0|16.0|0",
                    "Язык свиной|208|16.0|15.0|0",
                    "Говяжья вырезка|150|22.0|7.0|0",
                    "Антрекот говяжий|220|25.0|13.0|0",
                    "Рёбра свиные|321|15.0|29.0|0",
                    "Бекон|458|12.0|45.0|1.0",
                    "Ветчина|145|21.0|6.0|1.0",
                    "Карбонад|135|17.0|7.0|0",
                    "Буженина|260|17.0|21.0|0",
                    "Колбаса варёная|250|12.0|22.0|1.5",
                    "Колбаса докторская|257|13.0|22.0|1.5",
                    "Колбаса сырокопчёная|420|24.0|35.0|2.0",
                    "Сосиски молочные|266|11.0|23.0|1.6",
                    "Сардельки|322|10.0|31.0|1.5",
                    "Котлета куриная|190|18.0|10.0|8.0",
                    "Котлета говяжья|230|17.0|15.0|9.0",
                    "Шашлык из свинины|280|18.0|22.0|2.0",
                    "Шашлык из курицы|190|25.0|9.0|1.0",
                    "Курица запечённая|190|27.0|9.0|0",
                    "Говядина тушёная|220|25.0|12.0|0",
                    "Голубцы с мясом|150|9.0|8.0|11.0"
            });

            addCategory(db, "Овощи", new String[]{
                    "Огурец свежий|15|0.8|0.1|3.6",
                    "Помидор|18|0.9|0.2|3.9",
                    "Картофель|77|2.0|0.1|17.0",
                    "Морковь|41|0.9|0.2|9.6",
                    "Капуста белокочанная|25|1.3|0.1|5.8",
                    "Капуста красно кочанная|31|1.4|0.2|7.4",
                    "Брокколи|34|2.8|0.4|6.6",
                    "Цветная капуста|25|1.9|0.3|5.0",
                    "Болгарский перец|27|1.0|0.3|6.0",
                    "Кабачок|17|1.2|0.3|3.1",
                    "Баклажан|25|1.0|0.2|6.0",
                    "Свёкла|43|1.6|0.2|9.6",
                    "Лук репчатый|40|1.1|0.1|9.3",
                    "Лук зелёный|32|1.8|0.2|7.3",
                    "Чеснок|149|6.4|0.5|33.1",
                    "Редис|16|0.7|0.1|3.4",
                    "Редька|36|1.9|0.2|6.7",
                    "Репа|28|0.9|0.1|6.4",
                    "Тыква|26|1.0|0.1|6.5",
                    "Шпинат|23|2.9|0.4|3.6",
                    "Салат листовой|15|1.4|0.2|2.9",
                    "Руккола|25|2.6|0.7|3.7",
                    "Пекинская капуста|16|1.2|0.2|3.2",
                    "Брюссельская капуста|43|3.4|0.3|9.0",
                    "Фасоль стручковая|31|1.8|0.2|7.0",
                    "Горошек зелёный|81|5.4|0.4|14.5",
                    "Кукуруза|86|3.4|1.5|18.7",
                    "Спаржа|20|2.2|0.1|3.9",
                    "Сельдерей|16|0.7|0.2|3.0",
                    "Пастернак|75|1.2|0.3|18.0",
                    "Корень петрушки|51|1.5|0.6|10.1",
                    "Хрен|56|3.2|0.4|10.5",
                    "Имбирь|80|1.8|0.8|18.0",
                    "Авокадо|160|2.0|14.7|8.5",
                    "Оливки|145|1.0|15.0|4.0",
                    "Маслины|115|0.8|10.7|6.3",
                    "Грибы шампиньоны|22|3.1|0.3|3.3",
                    "Грибы вешенки|33|3.3|0.4|6.1",
                    "Белые грибы|34|3.7|1.7|1.1",
                    "Лисички|19|1.5|0.5|1.1",
                    "Огурцы солёные|11|0.8|0.1|1.7",
                    "Помидоры черри|18|0.9|0.2|3.9",
                    "Квашеная капуста|19|0.9|0.1|4.3",
                    "Морковь варёная|35|0.8|0.2|8.2",
                    "Картофель отварной|82|2.0|0.4|17.0",
                    "Картофель запеченный|93|2.5|0.1|21.0",
                    "Капуста тушёная|75|1.8|3.5|8.0",
                    "Брокколи на пару|35|2.4|0.4|7.2",
                    "Фасоль красная|127|8.7|0.5|22.8",
                    "Чечевица|116|9.0|0.4|20.1"
            });

            addCategory(db, "Еда и гарниры", new String[]{
                    "Рис белый отварной|130|2.7|0.3|28.0",
                    "Рис бурый отварной|111|2.6|0.9|23.0",
                    "Гречка отварная|110|4.2|1.1|21.3",
                    "Овсянка на воде|88|3.0|1.7|15.0",
                    "Макароны отварные|157|5.8|0.9|30.9",
                    "Спагетти отварные|158|5.8|0.9|30.9",
                    "Картофельное пюре|110|2.0|4.0|17.0",
                    "Перловка отварная|123|2.3|0.4|28.2",
                    "Пшённая каша|119|3.5|1.3|23.7",
                    "Кукурузная каша|86|2.1|0.4|19.0",
                    "Булгур отварной|83|3.1|0.2|18.6",
                    "Киноа отварная|120|4.4|1.9|21.3",
                    "Кускус отварной|112|3.8|0.2|23.2",
                    "Плов с говядиной|180|8.0|7.0|21.0",
                    "Плов с курицей|160|9.0|5.0|20.0",
                    "Борщ|49|1.5|2.0|6.0",
                    "Щи|35|1.5|1.5|4.0",
                    "Куриный суп|45|4.0|2.0|3.0",
                    "Гороховый суп|66|4.0|2.0|8.0",
                    "Суп грибной|39|1.5|2.0|4.0",
                    "Суп овощной|28|1.2|0.8|4.5",
                    "Солянка|75|4.0|5.0|3.0",
                    "Окрошка|75|3.5|4.0|6.0",
                    "Пельмени|275|12.0|12.0|30.0",
                    "Вареники с картошкой|190|4.0|5.0|32.0",
                    "Вареники с творогом|220|12.0|5.0|31.0",
                    "Голубцы|150|9.0|8.0|11.0",
                    "Фаршированные перцы|130|7.0|7.0|10.0",
                    "Омлет|154|11.0|11.0|1.0",
                    "Яичница|196|14.0|15.0|1.0",
                    "Яйцо варёное|155|13.0|11.0|1.1",
                    "Блины|227|6.0|7.0|34.0",
                    "Оладьи|230|6.0|8.0|34.0",
                    "Сырники|183|18.0|8.0|15.0",
                    "Пицца Маргарита|250|11.0|10.0|29.0",
                    "Пицца Пепперони|298|13.0|14.0|29.0",
                    "Бургер с говядиной|295|17.0|14.0|25.0",
                    "Шаурма с курицей|190|12.0|8.0|18.0",
                    "Сэндвич с курицей|220|14.0|7.0|25.0",
                    "Бутерброд с сыром|280|12.0|15.0|24.0",
                    "Гречка с грибами|125|4.0|3.0|21.0",
                    "Рис с овощами|120|3.0|2.0|23.0",
                    "Макароны с сыром|220|9.0|8.0|28.0",
                    "Лазанья|135|8.0|7.0|11.0",
                    "Рагу овощное|80|2.0|4.0|10.0",
                    "Курица с рисом|165|13.0|4.0|19.0",
                    "Картофель фри|312|3.4|15.0|41.0",
                    "Драники|190|4.0|10.0|22.0",
                    "Каша манная на молоке|98|3.0|3.2|15.0",
                    "Запеканка картофельная|130|5.0|6.0|14.0",
                    "Рататуй|65|1.5|3.0|8.0"
            });

            addCategory(db, "Молочные продукты", new String[]{
                    "Молоко 0.5%|35|3.0|0.5|4.9",
                    "Молоко 1.5%|44|3.0|1.5|4.8",
                    "Молоко 2.5%|52|2.8|2.5|4.7",
                    "Молоко 3.2%|60|2.9|3.2|4.7",
                    "Молоко безлактозное|60|3.0|3.2|4.8",
                    "Кефир 1%|40|3.0|1.0|4.0",
                    "Кефир 2.5%|53|2.9|2.5|4.0",
                    "Кефир 3.2%|59|2.9|3.2|4.0",
                    "Ряженка 2.5%|54|2.9|2.5|4.2",
                    "Ряженка 4%|67|2.8|4.0|4.2",
                    "Творог 0%|72|16.5|0.0|1.3",
                    "Творог 5%|121|17.2|5.0|1.8",
                    "Творог 9%|159|16.7|9.0|2.0",
                    "Творог 18%|236|14.0|18.0|2.8",
                    "Сметана 10%|119|3.0|10.0|3.9",
                    "Сметана 15%|158|2.6|15.0|3.6",
                    "Сметана 20%|206|2.5|20.0|3.4",
                    "Йогурт натуральный|60|4.0|3.0|5.0",
                    "Йогурт греческий|66|5.0|3.2|4.2",
                    "Йогурт клубничный|97|4.0|2.5|14.0",
                    "Йогурт питьевой|75|3.0|2.0|11.0",
                    "Сыр Российский|363|24.0|29.0|0",
                    "Сыр Гауда|356|25.0|27.0|2.2",
                    "Сыр Чеддер|403|25.0|33.0|1.3",
                    "Сыр Моцарелла|280|28.0|17.0|3.1",
                    "Сыр Пармезан|392|33.0|29.0|0",
                    "Сыр Адыгейский|240|18.0|14.0|1.5",
                    "Брынза|260|17.0|20.0|0",
                    "Фета|264|14.0|21.0|4.0",
                    "Сыр плавленый|300|16.0|26.0|2.0",
                    "Масло сливочное 72.5%|662|0.8|72.5|1.3",
                    "Масло сливочное 82.5%|748|0.5|82.5|0.8",
                    "Сливки 10%|119|3.0|10.0|4.0",
                    "Сливки 20%|206|2.5|20.0|3.7",
                    "Сливки 33%|322|2.2|33.0|3.0",
                    "Сгущённое молоко|321|7.2|8.5|56.0",
                    "Молочная сыворотка|27|0.8|0.1|5.1",
                    "Айран|24|1.1|1.0|2.5",
                    "Кумыс|50|2.0|2.0|5.0",
                    "Простокваша|59|2.9|3.2|4.1",
                    "Варенец|53|2.9|2.5|4.1",
                    "Козье молоко|68|3.6|4.1|4.5",
                    "Козий сыр|364|22.0|30.0|0.1",
                    "Молочный коктейль|100|3.0|3.0|15.0",
                    "Пудинг молочный|120|3.5|3.0|20.0",
                    "Творожная масса|230|12.0|15.0|12.0",
                    "Творожный сыр|342|6.0|34.0|4.0",
                    "Мацони|60|3.0|3.2|4.0",
                    "Йогурт обезжиренный|45|4.5|0.2|6.0",
                    "Сыр рикотта|174|11.0|13.0|3.0"
            });

            addCategory(db, "Сладости", new String[]{
                    "Шоколад молочный|535|7.6|30.0|59.0",
                    "Шоколад тёмный|546|5.0|31.0|60.0",
                    "Шоколад белый|539|5.9|32.0|59.0",
                    "Шоколад с орехами|570|8.0|38.0|48.0",
                    "Шоколад с изюмом|490|6.0|26.0|59.0",
                    "Шоколадная паста|539|6.3|30.9|57.5",
                    "Конфеты карамельные|380|0.0|0.1|95.0",
                    "Конфеты шоколадные|480|4.0|24.0|60.0",
                    "Ирис|430|3.0|8.0|87.0",
                    "Леденцы|390|0.0|0.0|98.0",
                    "Зефир|326|0.8|0.1|79.0",
                    "Пастила|310|0.5|0.0|80.0",
                    "Мармелад|321|0.1|0.0|79.0",
                    "Желейные конфеты|330|3.0|0.1|78.0",
                    "Халва подсолнечная|523|11.6|29.7|54.0",
                    "Козинаки|530|14.0|31.0|49.0",
                    "Мёд|304|0.3|0.0|82.0",
                    "Варенье клубничное|250|0.3|0.1|65.0",
                    "Варенье малиновое|273|0.6|0.2|70.0",
                    "Сгущёнка варёная|315|7.5|8.5|55.0",
                    "Печенье овсяное|437|6.5|14.0|70.0",
                    "Печенье песочное|460|6.0|22.0|62.0",
                    "Печенье сахарное|417|7.0|9.0|74.0",
                    "Печенье шоколадное|480|6.0|23.0|64.0",
                    "Пряники|350|5.0|2.0|80.0",
                    "Вафли сливочные|510|5.0|26.0|63.0",
                    "Вафли шоколадные|520|5.5|28.0|61.0",
                    "Торт Наполеон|350|5.0|20.0|38.0",
                    "Торт Медовик|390|5.0|18.0|53.0",
                    "Торт Прага|430|6.0|23.0|50.0",
                    "Торт бисквитный|340|5.0|12.0|53.0",
                    "Чизкейк|321|6.0|23.0|25.0",
                    "Эклер|300|5.0|20.0|25.0",
                    "Профитроли|280|6.0|18.0|23.0",
                    "Круассан|406|8.0|21.0|45.0",
                    "Булочка с корицей|350|6.0|12.0|55.0",
                    "Пончик|452|5.0|25.0|51.0",
                    "Маффин|377|6.0|16.0|53.0",
                    "Кекс|360|6.0|15.0|50.0",
                    "Пирожное Картошка|350|5.0|18.0|42.0",
                    "Безе|304|2.6|0.0|80.0",
                    "Мороженое пломбир|230|3.7|15.0|20.0",
                    "Мороженое шоколадное|240|4.0|14.0|25.0",
                    "Мороженое фруктовое|120|1.0|2.0|25.0",
                    "Щербет|140|2.0|3.0|27.0",
                    "Пахлава|430|6.0|24.0|48.0",
                    "Рахат-лукум|350|1.0|0.5|87.0",
                    "Сладкая кукурузная палочка|354|4.0|8.0|75.0",
                    "Пирог яблочный|237|2.4|9.0|36.0"
            });

            addCategory(db, "Фрукты", new String[]{
                    "Яблоко|52|0.3|0.2|14.0",
                    "Банан|89|1.1|0.3|23.0",
                    "Апельсин|47|0.9|0.1|12.0",
                    "Мандарин|53|0.8|0.3|13.0",
                    "Груша|57|0.4|0.1|15.0",
                    "Киви|61|1.1|0.5|15.0",
                    "Виноград|69|0.7|0.2|18.0",
                    "Клубника|33|0.7|0.3|7.7",
                    "Малина|52|1.2|0.7|12.0",
                    "Черника|57|0.7|0.3|14.0",
                    "Голубика|57|0.7|0.3|14.0",
                    "Ежевика|43|1.4|0.5|10.0",
                    "Арбуз|30|0.6|0.2|7.6",
                    "Дыня|34|0.8|0.2|8.2",
                    "Манго|60|0.8|0.4|15.0",
                    "Ананас|50|0.5|0.1|13.0",
                    "Персик|39|0.9|0.3|10.0",
                    "Нектарин|44|1.1|0.3|11.0",
                    "Абрикос|48|1.4|0.4|11.0",
                    "Слива|46|0.7|0.3|11.0",
                    "Черешня|63|1.1|0.2|16.0",
                    "Вишня|50|1.0|0.3|12.0",
                    "Гранат|83|1.7|1.2|19.0",
                    "Лимон|29|1.1|0.3|9.0",
                    "Грейпфрут|42|0.8|0.1|11.0",
                    "Помело|38|0.8|0.0|10.0",
                    "Лайм|30|0.7|0.2|11.0",
                    "Папайя|43|0.5|0.3|11.0",
                    "Маракуйя|97|2.2|0.7|23.0",
                    "Гуава|68|2.6|1.0|14.0",
                    "Хурма|70|0.6|0.2|19.0",
                    "Инжир свежий|74|0.8|0.3|19.0",
                    "Финики свежие|142|1.5|0.1|37.0",
                    "Кокос|354|3.3|33.5|15.2",
                    "Авокадо|160|2.0|14.7|8.5",
                    "Клюква|46|0.4|0.1|12.0",
                    "Облепиха|82|1.2|5.4|5.7",
                    "Смородина чёрная|63|1.4|0.4|15.0",
                    "Смородина красная|56|1.4|0.2|13.0",
                    "Крыжовник|44|0.9|0.6|10.0",
                    "Айва|57|0.4|0.1|15.0",
                    "Мушмула|47|0.4|0.2|12.0",
                    "Фейхоа|61|0.7|0.4|15.0",
                    "Кумкват|71|1.9|0.9|16.0",
                    "Личи|66|0.8|0.4|17.0",
                    "Питахайя|50|1.1|0.4|11.0",
                    "Джекфрут|95|1.7|0.6|23.0",
                    "Черимойя|75|1.6|0.7|18.0",
                    "Саподилла|83|0.4|1.1|20.0",
                    "Рамбутан|68|0.9|0.2|16.0"
            });

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void addCategory(SQLiteDatabase db, String category, String[] items) {
        for (String item : items) {
            String[] parts = item.split("\\|", -1);

            if (parts.length != 5) {
                continue;
            }

            try {
                String name = parts[0].trim();

                if (name.isEmpty()) {
                    continue;
                }

                Cursor cursor = db.rawQuery(
                        "SELECT id FROM products WHERE name=? AND category=? LIMIT 1",
                        new String[]{name, category}
                );

                boolean exists;
                try {
                    exists = cursor.moveToFirst();
                } finally {
                    cursor.close();
                }

                if (exists) {
                    continue;
                }

                int calories = Integer.parseInt(parts[1].trim());
                double protein = Double.parseDouble(parts[2].trim());
                double fat = Double.parseDouble(parts[3].trim());
                double carbs = Double.parseDouble(parts[4].trim());

                if (calories < 0 || protein < 0 || fat < 0 || carbs < 0) {
                    continue;
                }

                ContentValues cv = new ContentValues();
                cv.put("name", name);
                cv.put("category", category);
                cv.put("calories", calories);
                cv.put("protein", protein);
                cv.put("fat", fat);
                cv.put("carbs", carbs);

                db.insert("products", null, cv);

            } catch (NumberFormatException e) {
                android.util.Log.e("DatabaseHelper",
                        "Ошибка данных продукта: " + item, e);
            }
        }
    }
}