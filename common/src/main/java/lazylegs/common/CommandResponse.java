package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Κατάσταση ανελκυστήρα. Απάντηση του GET /api/status και του POST /api/commands,
 * και στοιχείο της λίστας του GET /api/elevators.
 * JSON: { "elevatorId": "B", "elevatorState": "MOVING", "currentFloor": 3, "nextStops": [5, 7],
 * "passengers": 4, "capacity": 8, "direction": "UP" }
 *
 * @param elevatorId    το γράμμα του ανελκυστήρα
 * @param elevatorState IDLE, MOVING, DOORS_OPEN ή MAINTENANCE
 * @param currentFloor  ο τρέχων όροφος
 * @param nextStops     οι επόμενες στάσεις, με τη σειρά
 * @param passengers    όσοι έχουν ανατεθεί στον ανελκυστήρα και δεν έχουν ακόμη αποβιβαστεί,
 *                      είτε είναι ήδη μέσα είτε περιμένουν να μπουν
 * @param capacity      πόσα άτομα χωράει
 * @param direction     UP ή DOWN όταν έχει στάσεις πάνω ή κάτω από τον τρέχοντα όροφο, αλλιώς NONE
 */
public record CommandResponse(
        @JsonProperty(required = true) String elevatorId,
        @JsonProperty(required = true) ElevatorState elevatorState,
        @JsonProperty(required = true) int currentFloor,
        @JsonProperty(required = true) List<Integer> nextStops,
        @JsonProperty(required = true) int passengers,
        @JsonProperty(required = true) int capacity,
        @JsonProperty(required = true) ElevatorDirection direction) {

    /** Έλεγχοι και αμετάβλητη λίστα στάσεων. */
    public CommandResponse {
        ElevatorIds.require(elevatorId);
        Floors.requireNonNegative(currentFloor, "currentFloor");
        if (passengers < 0) {
            throw new IllegalArgumentException("passengers must be >= 0, got: " + passengers);
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1, got: " + capacity);
        }
        nextStops = nextStops == null ? List.of() : List.copyOf(nextStops);
    }

    /** true αν δεν δέχεται άλλον επιβάτη (passengers >= capacity). (Δεν γράφεται στο JSON.) */
    @JsonIgnore
    public boolean isFull() {
        return passengers >= capacity;
    }
}
