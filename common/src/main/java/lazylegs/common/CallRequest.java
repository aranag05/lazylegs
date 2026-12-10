package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Κλήση επιβάτη από την οθόνη ορόφου. Σώμα του POST /api/calls (UI → Κεντρικό).
 * JSON: { "fromFloor": 0, "toFloor": 12 }
 *
 * @param fromFloor ο όροφος όπου βρίσκεται ο επιβάτης
 * @param toFloor   ο όροφος προορισμού
 */
public record CallRequest(
        @JsonProperty(required = true) int fromFloor,
        @JsonProperty(required = true) int toFloor) {

    /** Έλεγχοι κατά τη δημιουργία: όροφοι >= 0 και διαφορετικοί μεταξύ τους. */
    public CallRequest {
        Floors.requireNonNegative(fromFloor, "fromFloor");
        Floors.requireNonNegative(toFloor, "toFloor");
        if (fromFloor == toFloor) {
            throw new IllegalArgumentException("fromFloor and toFloor must differ: " + fromFloor);
        }
    }

    /** true αν ο επιβάτης θέλει να ανέβει. (Δεν γράφεται στο JSON.) */
    @JsonIgnore
    public boolean isGoingUp() {
        return toFloor > fromFloor;
    }
}
