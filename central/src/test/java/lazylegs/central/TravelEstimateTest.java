package lazylegs.central;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;
import org.junit.jupiter.api.Test;

class TravelEstimateTest {

    /** Ανελκυστήρας με κλειστές πόρτες, χωρίς επιβάτες, χωρητικότητα 8. */
    static CommandResponse at(String id, int floor, ElevatorDirection direction, Integer... stops) {
        ElevatorState state = stops.length == 0 ? ElevatorState.IDLE : ElevatorState.MOVING;
        return new CommandResponse(id, state, floor, List.of(stops), 0, 8, direction);
    }

    @Test
    void idleElevatorGoesStraight() {
        assertEquals(7, TravelEstimate.floorsToReach(at("A", 10, ElevatorDirection.NONE), 3));
    }

    @Test
    void floorAheadIsReachedOnTheWay() {
        assertEquals(5, TravelEstimate.floorsToReach(at("A", 5, ElevatorDirection.UP, 20), 10));
    }

    @Test
    void floorBehindNeedsTurnAtLastStop() {
        // 5 → 20 (15 όροφοι) και μετά 20 → 2 (18 όροφοι)
        assertEquals(33, TravelEstimate.floorsToReach(at("A", 5, ElevatorDirection.UP, 20), 2));
    }

    @Test
    void countsStopsBeforePickup() {
        CommandResponse s = at("A", 0, ElevatorDirection.UP, 3, 6, 12);
        assertEquals(2, TravelEstimate.stopsBefore(s, 10));
        assertEquals(1, TravelEstimate.stopsBetween(s, 4, 12));
    }

    @Test
    void countsOnlyStopsNotAlreadyPlanned() {
        CommandResponse s = at("A", 0, ElevatorDirection.UP, 0, 12);
        assertEquals(0, TravelEstimate.newStops(s, new CallRequest(0, 12)));
        assertEquals(1, TravelEstimate.newStops(s, new CallRequest(0, 15)));
    }

    @Test
    void openDoorsAtPickupAreNotANewStop() {
        CommandResponse open = new CommandResponse("A", ElevatorState.DOORS_OPEN, 0, List.of(12), 1, 8,
                ElevatorDirection.UP);
        assertEquals(0, TravelEstimate.newStops(open, new CallRequest(0, 12)));
    }
}
