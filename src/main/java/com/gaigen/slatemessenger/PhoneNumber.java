package com.gaigen.slatemessenger;

import java.util.Locale;
import java.util.OptionalInt;

public final class PhoneNumber {
    public static final int FIRST = 1_000_000;
    public static final int LAST = 9_999_999;
    public static final String DEFAULT_PREFIX = "999";

    private PhoneNumber() {}

    public static boolean valid(int value) {
        return value > 0 && value <= LAST;
    }

    public static OptionalInt parse(String input) {
        return parse(input, DEFAULT_PREFIX);
    }

    public static boolean validPrefix(String prefix) {
        return prefix.matches("[0-9]{3}");
    }

    public static OptionalInt parse(String input, String prefix) {
        var compact = input.strip().replace(" ", "").replace("-", "");
        if (compact.startsWith("+" + prefix)) compact = compact.substring(4);
        if (!compact.matches("[0-9]{7}")) return OptionalInt.empty();
        int value = Integer.parseInt(compact);
        return valid(value) ? OptionalInt.of(value) : OptionalInt.empty();
    }

    public static String display(int value) {
        return display(value, DEFAULT_PREFIX);
    }

    public static String display(int value, String prefix) {
        return String.format(Locale.ROOT, "+%s %03d %02d %02d",
                prefix, value / 10_000, value / 100 % 100, value % 100);
    }

    public static String clipboard(int value) {
        return clipboard(value, DEFAULT_PREFIX);
    }

    public static String clipboard(int value, String prefix) {
        return String.format(Locale.ROOT, "+%s%07d", prefix, value);
    }
}
