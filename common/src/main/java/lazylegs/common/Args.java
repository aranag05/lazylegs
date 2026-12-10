package lazylegs.common;

import java.util.HashMap;
import java.util.Map;

/**
 * Παράμετροι γραμμής εντολών της μορφής --όνομα τιμή ή --όνομα=τιμή,
 * π.χ. --floor 0 --central http://localhost:8080 ή --elevators=10.
 */
public final class Args {

    private final Map<String, String> values = new HashMap<>();

    /** Διαβάζει τις παραμέτρους. Πετάει IllegalArgumentException αν κάποια δεν έχει τιμή. */
    public Args(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String key = args[i];
            if (!key.startsWith("--")) {
                throw new IllegalArgumentException("Expected --name, got: " + key);
            }
            int equals = key.indexOf('=');
            if (equals > 2) {
                values.put(key.substring(2, equals), key.substring(equals + 1));
                continue;
            }
            if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                throw new IllegalArgumentException("Missing value for " + key);
            }
            values.put(key.substring(2), args[++i]);
        }
    }

    /** Η τιμή της παραμέτρου, ή null αν δεν δόθηκε. */
    public String get(String name) {
        return values.get(name);
    }

    /** Η τιμή, ή η προεπιλογή αν δεν δόθηκε. */
    public String get(String name, String defaultValue) {
        return values.getOrDefault(name, defaultValue);
    }

    /** Υποχρεωτική παράμετρος. */
    public String require(String name) {
        String value = values.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter --" + name);
        }
        return value;
    }

    /** Ακέραια παράμετρος με προεπιλογή. */
    public int getInt(String name, int defaultValue) {
        String value = values.get(name);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + name + " must be a number, got: " + value, e);
        }
    }

    /** Υποχρεωτική ακέραια παράμετρος. */
    public int requireInt(String name) {
        require(name);
        return getInt(name, 0);
    }
}
