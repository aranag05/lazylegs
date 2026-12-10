package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Εντολή του κεντρικού προς ανελκυστήρα: ένας επιβάτης προς παραλαβή και αποβίβαση.
 * Σώμα του POST /api/commands (Κεντρικό → Ανελκυστήρας). Τη σειρά των στάσεων την αποφασίζει
 * ο ανελκυστήρας.
 * JSON: { "pickupFloor": 0, "destinationFloor": 12 }
 *
 * @param pickupFloor      όροφος παραλαβής
 * @param destinationFloor όροφος αποβίβασης
 */
public record CommandRequest(
        @JsonProperty(required = true) int pickupFloor,
        @JsonProperty(required = true) int destinationFloor) {

    /** Έλεγχοι ορόφων: >= 0 και διαφορετικοί μεταξύ τους. */
    public CommandRequest {
        Floors.requireNonNegative(pickupFloor, "pickupFloor");
        Floors.requireNonNegative(destinationFloor, "destinationFloor");
        if (pickupFloor == destinationFloor) {
            throw new IllegalArgumentException(
                    "pickupFloor and destinationFloor must differ: " + pickupFloor);
        }
    }
}
