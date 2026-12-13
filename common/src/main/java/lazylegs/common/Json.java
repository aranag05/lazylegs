package lazylegs.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Μετατροπή αντικειμένων Java σε JSON και αντίστροφα, με τις ίδιες ρυθμίσεις σε όλο το σύστημα.
 *
 * <p>Τα ονόματα των πεδίων JSON είναι ΑΚΡΙΒΩΣ τα ονόματα των πεδίων των records
 * (π.χ. fromFloor, toFloor), όπως στο docs/openapi.yaml. Κεφαλαία/πεζά μετράνε.
 *
 * <p>Δύο τρόποι ανάγνωσης:
 * <ul>
 *   <li>{@link #read}: αυστηρός, για ό,τι ΔΕΧΕΤΑΙ ένας server. Άγνωστο πεδίο
 *       (π.χ. "from" αντί για "fromFloor") ή αριθμητικό πεδίο που λείπει → σφάλμα 400.</li>
 *   <li>{@link #readLenient}: ανεκτικός, για απαντήσεις από ΑΛΛΑ υποσυστήματα. Αγνοεί επιπλέον
 *       πεδία, ώστε να μη σπάμε αν η ομάδα συνεργασίας προσθέσει κάτι στις απαντήσεις της.</li>
 * </ul>
 */
public final class Json {

    private static final ObjectMapper STRICT = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);

    private static final ObjectMapper LENIENT = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);

    private Json() {
    }

    /** Αντικείμενο Java → κείμενο JSON. */
    public static String write(Object value) {
        try {
            return STRICT.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot write JSON", e);
        }
    }

    /**
     * Αυστηρή ανάγνωση (για σώματα αιτημάτων). Πετάει IllegalArgumentException αν το JSON
     * έχει άγνωστο πεδίο, αν λείπει αριθμητικό πεδίο ή αν μια τιμή δεν είναι έγκυρη.
     */
    public static <T> T read(String json, Class<T> type) {
        return read(STRICT, json, type);
    }

    /** Ανεκτική ανάγνωση (για απαντήσεις άλλων υποσυστημάτων): αγνοεί επιπλέον πεδία. */
    public static <T> T readLenient(String json, Class<T> type) {
        return read(LENIENT, json, type);
    }

    private static <T> T read(ObjectMapper mapper, String json, Class<T> type) {
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            String detail = cause == e ? e.getOriginalMessage() : cause.getMessage();
            throw new IllegalArgumentException("Invalid JSON for " + type.getSimpleName()
                    + ": " + detail, e);
        }
    }
}
