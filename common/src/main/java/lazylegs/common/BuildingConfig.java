package lazylegs.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Διαμόρφωση κτιρίου. Απάντηση του GET /api/config του κεντρικού
 * (επέκταση της ομάδας LazyLegs, όχι μέρος των κοινών διεπαφών).
 * JSON: { "lowestFloor": 0, "highestFloor": 30, "elevators": ["A","B","C","D"] }
 *
 * @param lowestFloor  πάντα 0 (ισόγειο)
 * @param highestFloor ο ψηλότερος όροφος (2 έως 199)
 * @param elevators    τα γράμματα των ανελκυστήρων (2 έως 20)
 */
public record BuildingConfig(
        @JsonProperty(required = true) int lowestFloor,
        @JsonProperty(required = true) int highestFloor,
        @JsonProperty(required = true) List<String> elevators) {

    /** Έλεγχος των ορίων της εκφώνησης: 3–200 όροφοι, 2–20 ανελκυστήρες. */
    public BuildingConfig {
        if (lowestFloor != Floors.GROUND) {
            throw new IllegalArgumentException("lowestFloor must be 0, got: " + lowestFloor);
        }
        if (highestFloor < Floors.MIN_HIGHEST || highestFloor > Floors.MAX_HIGHEST) {
            throw new IllegalArgumentException("highestFloor must be 2-199, got: " + highestFloor);
        }
        if (elevators == null || elevators.size() < 2 || elevators.size() > 20) {
            throw new IllegalArgumentException("Building needs 2-20 elevators");
        }
        elevators.forEach(ElevatorIds::require);
        elevators = List.copyOf(elevators);
    }

    /** true αν ο όροφος υπάρχει σε αυτό το κτίριο. */
    public boolean hasFloor(int floor) {
        return floor >= lowestFloor && floor <= highestFloor;
    }
}
