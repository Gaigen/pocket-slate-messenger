package com.gaigen.slatemessenger;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

record NumberingConfig(String prefix, int firstNumber, int lastNumber, Map<String, Integer> reservedNumbers,
                       Set<Integer> reservedValues) {
    static final NumberingConfig DEFAULT = new NumberingConfig(PhoneNumber.DEFAULT_PREFIX,
            PhoneNumber.FIRST, PhoneNumber.LAST, Map.of(), Set.of());

    static NumberingConfig load(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                var defaults = new JsonObject();
                defaults.addProperty("prefix", DEFAULT.prefix);
                defaults.addProperty("firstNumber", "1000000");
                defaults.addProperty("lastNumber", "9999999");
                defaults.add("reservedNumbers", new JsonObject());
                Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(defaults) + "\n");
            }
            return parse(Files.readString(file));
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot read Slate Messenger numbering config " + file + ": " + e.getMessage(), e);
        }
    }

    static NumberingConfig parse(String json) {
        var root = JsonParser.parseString(json).getAsJsonObject();
        String prefix = root.has("prefix") ? root.get("prefix").getAsString() : DEFAULT.prefix;
        if (!PhoneNumber.validPrefix(prefix)) throw new IllegalArgumentException("prefix must contain three digits");
        int first = number(root, "firstNumber", DEFAULT.firstNumber);
        int last = number(root, "lastNumber", DEFAULT.lastNumber);
        if (first > last) throw new IllegalArgumentException("firstNumber must be at most lastNumber");

        Map<String, Integer> reservations = new HashMap<>();
        Set<Integer> values = new HashSet<>();
        if (root.has("reservedNumbers")) {
            for (var entry : root.getAsJsonObject("reservedNumbers").entrySet()) {
                var key = ownerKey(entry.getKey());
                int number = parseLocal(entry.getValue().getAsString(), "reservedNumbers." + key);
                if (reservations.putIfAbsent(key, number) != null || !values.add(number)) {
                    throw new IllegalArgumentException("Duplicate owner or number in reservedNumbers: " + key);
                }
            }
        }
        return new NumberingConfig(prefix, first, last, Map.copyOf(reservations), Set.copyOf(values));
    }

    Integer reservation(UUID owner, String username) {
        Integer number = reservedNumbers.get(owner.toString());
        if (number != null || username == null) return number;
        return reservedNumbers.get(username.toLowerCase(Locale.ROOT));
    }

    private static String ownerKey(String value) {
        if (value.matches("[A-Za-z0-9_]{3,16}")) return value.toLowerCase(Locale.ROOT);
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid username or UUID: " + value, ex);
        }
    }

    private static int number(JsonObject root, String field, int fallback) {
        return root.has(field) ? parseLocal(root.get(field).getAsString(), field) : fallback;
    }

    private static int parseLocal(String value, String field) {
        if (!value.matches("[0-9]{7}")) throw new IllegalArgumentException(field + " must contain seven digits");
        return PhoneNumber.parse(value).orElseThrow(() -> new IllegalArgumentException(field + " cannot be 0000000"));
    }
}
