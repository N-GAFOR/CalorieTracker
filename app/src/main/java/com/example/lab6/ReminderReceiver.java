package com.example.lab6;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.util.Random;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "sport_motivation_channel";

    private static final String[] MOTIVATION_QUOTES = {
            "Время подкрепиться! Не забудь записать приём пищи в трекер.",
            "Дисциплина — ключ к результату! Проверь свой баланс калорий на сегодня.",
            "Отличная форма начинается с правильного питания. Добавь свой обед или ужин!",
            "Каждый записанный грамм приближает тебя к спортивной цели!",
            "Не пропускай приёмы пищи: белок и энергия нужны для восстановления!",
            "Твоё тело — отражение твоих привычек. Сделай выбор в пользу здоровья!",
            "Не сдавайся! Маленькие шаги каждый день дают большой результат.",
            "Вода и сбалансированный рацион — лучшее топливо для твоих побед!",
            "Контроль калорий — это не строгая диета, а осознанный образ жизни.",
            "Ты сильнее, чем думаешь! Продолжай следить за нормой КБЖУ.",
            "Успех складывается из мелочей: запиши свой перекус прямо сейчас!",
            "Спорт + правильное питание = прогресс. Так держать!",
            "Не жди понедельника — создавай лучшую версию себя уже сегодня!",
            "Белок — главный строительный материал для мышц. Хватает ли его сегодня?",
            "Каждая тренировка эффективнее, когда питание под чётким контролем!",
            "Стабильность бьёт талант: отмечай каждый приём пищи без пропусков.",
            "Помни о своей цели! До идеального баланса осталось совсем немного.",
            "Правильный ужин — залог бодрого утра и отличного самочувствия.",
            "Загляни в дневник и проверь остаток калорий.",
            "Здоровье и энергия начинаются с твоей тарелки. Держи ритм!",
            "Не останавливайся, когда устал — останавливайся, когда достиг цели!",
            "Твой главный соперник — ты вчерашний. Стань сегодня на 1% лучше!",
            "Сбалансированный рацион — это инвестиция в здоровье.",
            "Не забывай про клетчатку и овощи: они дают сытость и витамины!",
            "Великие результаты начинаются с простого решения следить за собой.",
            "Пора проверить дневник питания: всё ли идёт по плану?",
            "Твоя энергия зависит от того, чем ты заправляешь свой организм.",
            "Умеренность и баланс — секрет отличного самочувствия каждый день.",
            "Выпей стакан чистой воды и отметь свой последний приём пищи!",
            "Сила воли — это мышца: тренируй её каждым осознанным выбором еды.",
            "Не ищи оправданий — ищи возможности стать сильнее и выносливее!",
            "Прогресс требует времени. Доверься процессу и веди учёт калорий.",
            "Полезная еда может быть вкусной! Посмотри идеи в каталоге продуктов.",
            "Твоё будущее здоровье создаётся тем, что ты ешь прямо сейчас.",
            "Даже небольшой шаг вперёд лучше, чем стоять на месте. Запиши обед!",
            "Никто не сделает эту работу за тебя. Держи фокус на своей цели!",
            "Красивая фигура строится на сбалансированном питании и активности.",
            "Будь верен своей цели, но гибок в методах. Проверь свой рацион!",
            "Каждый день — это новый шанс улучшить свои показатели!",
            "Углеводы — это энергия для мозга и мышц, главное — соблюдать баланс.",
            "Ты контролируешь свои привычки, а не они тебя. Так держать!",
            "Похвали себя за каждый день, когда ты уложился в дневную норму!",
            "Полезные жиры (рыба, орехи) важны для здоровья — не исключай их!",
            "Секрет успеха прост: планируй питание заранее и записывай всё.",
            "Твоя настойчивость обязательно приведёт тебя к цели!",
            "Не пропускай завтрак, если голоден: начни день с полноценного питания!",
            "Чем точнее учёт, тем лучше ты понимаешь свои пищевые привычки.",
            "Береги своё тело — это единственное место, где тебе предстоит жить.",
            "Отличная работа! Продолжай в том же духе!",
            "Чемпионы следят за каждой деталью. Проверь свой дневник калорий!"
    };

    @Override
    public void onReceive(Context context, Intent intent) {
        sendRandomMotivation(context);
    }

    public static void sendRandomMotivation(Context context) {
        if (context == null) {
            return;
        }

        String quote = MOTIVATION_QUOTES[
                new Random().nextInt(MOTIVATION_QUOTES.length)
                ];

        showNotification(context, "Счётчик калорий • Мотивация", quote);
    }

    public static void showNotification(Context context, String title, String message) {

        if (context == null || title == null || message == null) {
            return;
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(
                Context.NOTIFICATION_SERVICE);

        if (manager == null) {
            return;
        }

        createChannelIfNeeded(manager);

        Intent openAppIntent = new Intent(context, MainActivity.class);
        openAppIntent.setFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                1002,
                openAppIntent,
                flags
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setDefaults(NotificationCompat.DEFAULT_ALL)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true);

        if (canPostNotifications(context)) {
            manager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    private static void createChannelIfNeeded(NotificationManager manager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Мотивационные напоминания",
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription("Напоминания о контроле питания и мотивация");

            manager.createNotificationChannel(channel);
        }
    }

    private static boolean canPostNotifications(Context context) {
        // До Android 13 разрешение на уведомления не требуется
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }

        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED;
    }
}