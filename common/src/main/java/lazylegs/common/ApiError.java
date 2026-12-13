package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Κοινή μορφή σφάλματος για όλα τα υποσυστήματα.
 * JSON: { "error": "FLOOR_OUT_OF_RANGE", "message": "Ο όροφος 45 δεν υπάρχει (0–30)" }
 * (Λέγεται ApiError και όχι Error, γιατί η Java έχει ήδη την κλάση java.lang.Error.)
 *
 * @param error   σταθερός κωδικός, κεφαλαία με _
 * @param message μήνυμα για άνθρωπο
 */
public record ApiError(
        @JsonProperty(required = true) String error,
        @JsonProperty(required = true) String message) {
}
