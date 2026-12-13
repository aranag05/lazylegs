package lazylegs.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Έλεγχος ότι το JSON έχει ακριβώς τα ονόματα πεδίων των κοινών διεπαφών (docs/openapi.yaml),
 * και ότι λάθος ονόματα απορρίπτονται αντί να γίνονται σιωπηλά 0.
 */
class JsonTest {

    private static final String STATUS = "{\"elevatorId\":\"B\",\"elevatorState\":\"MOVING\","
            + "\"currentFloor\":3,\"nextStops\":[5,7],\"passengers\":4,\"capacity\":8,\"direction\":\"UP\"}";

    @Test
    void callRequestMatchesSpec() {
        assertEquals("{\"fromFloor\":0,\"toFloor\":12}", Json.write(new CallRequest(0, 12)));
        assertEquals(new CallRequest(0, 12),
                Json.read("{\"fromFloor\":0,\"toFloor\":12}", CallRequest.class));
    }

    @Test
    void callResponseMatchesSpec() {
        assertEquals("{\"assignedElevator\":\"C\"}", Json.write(new CallResponse("C")));
    }

    @Test
    void commandRequestMatchesSpec() {
        assertEquals("{\"pickupFloor\":0,\"destinationFloor\":12}",
                Json.write(new CommandRequest(0, 12)));
    }

    @Test
    void commandResponseMatchesSpec() {
        CommandResponse s = new CommandResponse("B", ElevatorState.MOVING, 3, List.of(5, 7), 4, 8,
                ElevatorDirection.UP);
        assertEquals(STATUS, Json.write(s));
        assertEquals(s, Json.read(STATUS, CommandResponse.class));
    }

    @Test
    void wrongFieldNameIsRejected() {
        // "destinationFloor" δεν είναι πεδίο του CallRequest: πρέπει σφάλμα, όχι toFloor = 0.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"fromFloor\":3,\"destinationFloor\":12}", CallRequest.class));
        assertTrue(e.getMessage().contains("destinationFloor") || e.getMessage().contains("toFloor"),
                e.getMessage());
    }

    @Test
    void missingFieldIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"fromFloor\":3}", CallRequest.class));
        assertThrows(IllegalArgumentException.class,
                () -> Json.read(STATUS.replace(",\"capacity\":8", ""), CommandResponse.class));
    }

    @Test
    void namesAreCaseSensitive() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"FromFloor\":0,\"ToFloor\":12}", CallRequest.class));
    }

    @Test
    void textInsteadOfNumberIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"fromFloor\":\"zero\",\"toFloor\":12}", CallRequest.class));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"fromFloor\":5,\"toFloor\":5}", CallRequest.class));
        assertThrows(IllegalArgumentException.class,
                () -> Json.read("{\"assignedElevator\":\"Z\"}", CallResponse.class));
    }

    @Test
    void enumValuesMustMatchExactly() {
        assertEquals(ElevatorDirection.UP, Json.read(STATUS, CommandResponse.class).direction());
        assertThrows(IllegalArgumentException.class,
                () -> Json.read(STATUS.replace("\"UP\"", "\"up\""), CommandResponse.class));
        assertThrows(IllegalArgumentException.class,
                () -> Json.read(STATUS.replace("\"MOVING\"", "\"RUNNING\""), CommandResponse.class));
    }

    @Test
    void optionalFieldsMayBeOmitted() {
        // Οι όροφοι επιβάτη χρειάζονται μόνο για PICKUP/DROPOFF· οι παράμετροι ανελκυστήρα είναι προαιρετικές.
        assertEquals(EventType.ARRIVED, Json.read("{\"elevator\":\"C\",\"type\":\"ARRIVED\",\"floor\":4,"
                + "\"timestamp\":\"2026-11-04T10:15:28Z\"}", ElevatorEvent.class).type());
        assertEquals(8, Json.read("{\"capacity\":8}", ElevatorParams.class).capacity().intValue());
    }

    @Test
    void lenientReadIgnoresExtraFieldsInResponses() {
        CallResponse a = Json.readLenient("{\"assignedElevator\":\"C\",\"eta\":20}", CallResponse.class);
        assertEquals("C", a.assignedElevator());
    }

    @Test
    void timestampsAreIsoText() {
        ElevatorEvent event = new ElevatorEvent("C", EventType.PICKUP, 0, 0, 12,
                Instant.parse("2026-11-04T10:15:30Z"));
        String json = Json.write(event);
        assertTrue(json.contains("\"timestamp\":\"2026-11-04T10:15:30Z\""), json);
        assertEquals(event, Json.read(json, ElevatorEvent.class));
    }
}
