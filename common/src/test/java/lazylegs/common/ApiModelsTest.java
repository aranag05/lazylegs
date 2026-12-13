package lazylegs.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Έλεγχοι ότι οι κλάσεις τηρούν τους κανόνες του docs/openapi.yaml. */
class ApiModelsTest {

    @Test
    void elevatorLettersAreAtoT() {
        assertTrue(ElevatorIds.isValid("A"));
        assertTrue(ElevatorIds.isValid("T"));
        assertFalse(ElevatorIds.isValid("U"));
        assertFalse(ElevatorIds.isValid("a"));
        assertFalse(ElevatorIds.isValid("AB"));
        assertFalse(ElevatorIds.isValid(null));
    }

    @Test
    void elevatorPortFollowsLetter() {
        assertEquals(8001, ElevatorIds.port("A"));
        assertEquals(8002, ElevatorIds.port("B"));
        assertEquals(8020, ElevatorIds.port("T"));
        assertEquals("http://localhost:8003", ElevatorIds.url("localhost", "C"));
    }

    @Test
    void elevatorLettersFromCount() {
        assertEquals(List.of("A", "B", "C", "D"), ElevatorIds.first(4));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.first(1));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.first(21));
    }

    @Test
    void buildingLimitsFollowAssignment() {
        assertDoesNotThrow(() -> new BuildingConfig(0, 30, List.of("A", "B")));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildingConfig(0, 1, List.of("A", "B")));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildingConfig(0, 200, List.of("A", "B")));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildingConfig(0, 30, List.of("A")));
        assertThrows(IllegalArgumentException.class,
                () -> new BuildingConfig(-1, 30, List.of("A", "B")));
    }

    @Test
    void buildingKnowsItsFloors() {
        BuildingConfig config = new BuildingConfig(0, 30, List.of("A", "B", "C", "D"));
        assertTrue(config.hasFloor(0));
        assertTrue(config.hasFloor(30));
        assertFalse(config.hasFloor(45));
    }

    @Test
    void callResponseNeedsValidLetter() {
        assertDoesNotThrow(() -> new CallResponse("C"));
        assertThrows(IllegalArgumentException.class, () -> new CallResponse("Z"));
    }

    @Test
    void pickupEventNeedsPassengerFloors() {
        Instant now = Instant.now();
        assertDoesNotThrow(() -> ElevatorEvent.of("C", EventType.ARRIVED, 0, now));
        assertDoesNotThrow(() -> new ElevatorEvent("C", EventType.PICKUP, 0, 0, 12, now));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorEvent.of("C", EventType.PICKUP, 0, now));
    }

    @Test
    void elevatorIsFullWhenPassengersReachCapacity() {
        CommandResponse full = new CommandResponse("A", ElevatorState.MOVING, 2, List.of(7), 8, 8,
                ElevatorDirection.UP);
        CommandResponse room = new CommandResponse("A", ElevatorState.MOVING, 2, List.of(7), 7, 8,
                ElevatorDirection.UP);
        assertTrue(full.isFull());
        assertFalse(room.isFull());
        assertThrows(IllegalArgumentException.class, () -> new CommandResponse("A", ElevatorState.IDLE,
                0, List.of(), -1, 8, ElevatorDirection.NONE));
        assertThrows(IllegalArgumentException.class, () -> new CommandResponse("A", ElevatorState.IDLE,
                0, List.of(), 0, 0, ElevatorDirection.NONE));
    }
}
