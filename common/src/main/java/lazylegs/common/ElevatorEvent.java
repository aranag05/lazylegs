package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Συμβάν ανελκυστήρα. Σώμα του POST /eval/events (επέκταση της ομάδας LazyLegs για την αξιολόγηση,
 * όχι μέρος των κοινών διεπαφών).
 *
 * <p>Στα PICKUP και DROPOFF υπάρχουν και οι όροφοι του επιβάτη (από το CommandRequest), ώστε
 * η αξιολόγηση να βρει σε ποια κλήση αντιστοιχούν.
 *
 * @param elevator         το γράμμα του ανελκυστήρα
 * @param type             ο τύπος του συμβάντος
 * @param floor            ο όροφος όπου συνέβη
 * @param pickupFloor      όροφος παραλαβής του επιβάτη (υποχρεωτικό για PICKUP και DROPOFF)
 * @param destinationFloor όροφος αποβίβασης του επιβάτη (υποχρεωτικό για PICKUP και DROPOFF)
 * @param timestamp        πότε συνέβη (UTC)
 */
public record ElevatorEvent(
        @JsonProperty(required = true) String elevator,
        @JsonProperty(required = true) EventType type,
        @JsonProperty(required = true) int floor,
        Integer pickupFloor,
        Integer destinationFloor,
        @JsonProperty(required = true) Instant timestamp) {

    /** Έλεγχοι: έγκυρο γράμμα, και όροφοι επιβάτη για PICKUP/DROPOFF. */
    public ElevatorEvent {
        ElevatorIds.require(elevator);
        Floors.requireNonNegative(floor, "floor");
        if ((type == EventType.PICKUP || type == EventType.DROPOFF)
                && (pickupFloor == null || destinationFloor == null)) {
            throw new IllegalArgumentException(type + " event needs pickupFloor and destinationFloor");
        }
    }

    /** Συμβάν χωρίς επιβάτη (ARRIVED, DEPARTED, DOORS_OPENED, DOORS_CLOSED). */
    public static ElevatorEvent of(String elevator, EventType type, int floor, Instant timestamp) {
        return new ElevatorEvent(elevator, type, floor, null, null, timestamp);
    }
}
