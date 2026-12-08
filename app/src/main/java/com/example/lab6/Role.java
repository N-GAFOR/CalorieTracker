package com.example.lab6;

import java.util.Locale;

public enum Role {

    USER,
    MANAGER,
    ADMIN;

    public static Role fromString(String value) {

        if (value == null || value.trim().isEmpty()) {
            return USER;
        }

        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return USER;
        }
    }

    public String toRussian() {

        switch (this) {
            case ADMIN:
                return "Администратор";

            case MANAGER:
                return "Менеджер";

            case USER:
            default:
                return "Пользователь";
        }
    }
}