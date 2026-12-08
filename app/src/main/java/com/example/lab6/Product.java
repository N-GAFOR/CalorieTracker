package com.example.lab6;

import java.util.Locale;

public class Product {

    private final int id;
    private final String name;
    private final String category;
    private final int calories;
    private final double protein;
    private final double fat;
    private final double carbs;

    public Product(
            int id,
            String name,
            String category,
            int calories,
            double protein,
            double fat,
            double carbs
    ) {
        this.id = id;
        this.name = name == null ? "" : name;
        this.category = category == null ? "" : category;
        this.calories = calories;
        this.protein = protein;
        this.fat = fat;
        this.carbs = carbs;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getCalories() {
        return calories;
    }

    public double getProtein() {
        return protein;
    }

    public double getFat() {
        return fat;
    }

    public double getCarbs() {
        return carbs;
    }

    @Override
    public String toString() {
        return String.format(
                Locale.US,
                "%s — %d ккал",
                name,
                calories
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product)) return false;
        Product other = (Product) o;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return id;
    }
}