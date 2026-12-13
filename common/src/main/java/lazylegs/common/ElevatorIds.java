package lazylegs.common;

import java.util.ArrayList;
import java.util.List;

/**
 * Κανόνες για τους ανελκυστήρες: ένα κεφαλαίο γράμμα από A έως T (2–20 ανελκυστήρες),
 * και θύρα 8001 + θέση του γράμματος (A = 8001, B = 8002, …), όπως στις κοινές διεπαφές.
 */
public final class ElevatorIds {

    /** Το πρώτο επιτρεπτό γράμμα. */
    public static final char FIRST = 'A';
    /** Το τελευταίο επιτρεπτό γράμμα (20ός ανελκυστήρας). */
    public static final char LAST = 'T';
    /** Η θύρα του ανελκυστήρα A· οι επόμενοι παίρνουν τις επόμενες θύρες. */
    public static final int FIRST_PORT = 8001;

    private ElevatorIds() {
    }

    /** true αν το id είναι ακριβώς ένα γράμμα από A έως T. */
    public static boolean isValid(String id) {
        return id != null && id.length() == 1 && id.charAt(0) >= FIRST && id.charAt(0) <= LAST;
    }

    /** Πετάει IllegalArgumentException αν το id δεν είναι έγκυρο. */
    public static String require(String id) {
        if (!isValid(id)) {
            throw new IllegalArgumentException("Elevator id must be a letter A-T, got: " + id);
        }
        return id;
    }

    /** Η θύρα του ανελκυστήρα: A = 8001, B = 8002, … */
    public static int port(String id) {
        return FIRST_PORT + (require(id).charAt(0) - FIRST);
    }

    /** Η διεύθυνση του ανελκυστήρα σε έναν υπολογιστή, π.χ. http://localhost:8002 για τον B. */
    public static String url(String host, String id) {
        return "http://" + host + ":" + port(id);
    }

    /** Τα πρώτα count γράμματα: A, B, C… (2 έως 20). */
    public static List<String> first(int count) {
        if (count < 2 || count > LAST - FIRST + 1) {
            throw new IllegalArgumentException("Number of elevators must be 2-20, got: " + count);
        }
        List<String> result = new ArrayList<>();
        for (char c = FIRST; result.size() < count; c++) {
            result.add(String.valueOf(c));
        }
        return result;
    }
}
