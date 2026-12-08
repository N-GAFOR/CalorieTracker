package com.example.lab6;

import java.util.Objects;

public class User {

    private final int id;
    private final String name;
    private final String login;
    private final Role role;
    private final int dailyGoal;
    private final double weight;
    private final double height;
    private final double goalWeight;
    private final long createdAt;

    public User(
            int id,
            String name,
            String login,
            Role role,
            int dailyGoal,
            double weight,
            double height,
            double goalWeight,
            long createdAt
    ) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.login = login == null ? "" : login;
        this.role = role == null ? Role.USER : role;
        this.dailyGoal = dailyGoal;
        this.weight = weight;
        this.height = height;
        this.goalWeight = goalWeight;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLogin() {
        return login;
    }

    public Role getRole() {
        return role;
    }

    public int getDailyGoal() {
        return dailyGoal;
    }

    public double getWeight() {
        return weight;
    }

    public double getHeight() {
        return height;
    }

    public double getGoalWeight() {
        return goalWeight;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public double getBmi() {

        if (weight <= 0 || height <= 0) {
            return 0;
        }

        double h = height / 100.0;

        return weight / (h * h);
    }

    public String getBmiCategory() {

        double bmi = getBmi();

        if (bmi <= 0) return "—";
        if (bmi < 18.5) return "Недостаток веса";
        if (bmi < 25) return "Норма";
        if (bmi < 30) return "Избыток веса";

        return "Ожирение";
    }

    @Override
    public String toString() {
        return name + " (" + login + ") — " + role.toRussian();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User other = (User) o;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}