package lazylegs.common;

/**
 * Κανόνες για τους ορόφους: ισόγειο = 0, χωρίς υπόγεια, 3–200 όροφοι συνολικά.
 */
public final class Floors {

    /** Ο χαμηλότερος όροφος (ισόγειο). */
    public static final int GROUND = 0;
    /** Ελάχιστος ψηλότερος όροφος (3 όροφοι: 0, 1, 2). */
    public static final int MIN_HIGHEST = 2;
    /** Μέγιστος ψηλότερος όροφος (200 όροφοι: 0 έως 199). */
    public static final int MAX_HIGHEST = 199;

    private Floors() {
    }

    /** Πετάει IllegalArgumentException αν ο όροφος είναι αρνητικός. */
    public static int requireNonNegative(int floor, String name) {
        if (floor < GROUND) {
            throw new IllegalArgumentException(name + " must be >= 0, got: " + floor);
        }
        return floor;
    }
}
