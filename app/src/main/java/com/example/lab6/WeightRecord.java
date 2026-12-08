package com.example.lab6;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class WeightRecord {

    private final int id;
    private final double weight;
    private final long date;

    public WeightRecord(int id, double weight, long date) {
        this.id = id;
        this.weight = weight;
        this.date = date;
    }

    public int getId() {
        return id;
    }

    public double getWeight() {
        return weight;
    }

    public long getDate() {
        return date;
    }

    @NonNull
    @Override
    public String toString() {
        SimpleDateFormat fmt = new SimpleDateFormat(
                "dd.MM.yyyy",
                Locale.getDefault()
        );

        return fmt.format(new Date(date)) + " — "
                + String.format(Locale.getDefault(), "%.1f", weight) + " кг";
    }
}