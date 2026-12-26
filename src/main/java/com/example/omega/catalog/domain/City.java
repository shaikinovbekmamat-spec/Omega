package com.example.omega.catalog.domain;

import java.util.Locale;

public enum City {
    BISHKEK("Бишкек"), KARAKOL("Каракол");

    public final String label;

    City(String label) {
        this.label = label;
    }

    public static City parse(String value) {
        if (value == null) return BISHKEK;
        for (City city : values()) {
            if (city.name().equals(value.trim().toUpperCase(Locale.ROOT)) || city.label.equalsIgnoreCase(value.trim()))
                return city;
        }
        throw new IllegalArgumentException("Неизвестный город");
    }
}
