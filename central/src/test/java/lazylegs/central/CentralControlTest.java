package lazylegs.central;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.javalin.Javalin;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lazylegs.common.BuildingConfig;
import lazylegs.common.CallRequest;
import lazylegs.common.CallResponse;
import lazylegs.common.CommandRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;
import lazylegs.common.OperationParams;
import lazylegs.common.RestClient;
import lazylegs.common.RestException;
import lazylegs.common.Web;
import org.junit.jupiter.api.Test;

class CentralControlTest {

    /*
    Fake elevators on the ground floor, with no network: they answer GET /api/status
    and POST /api/commands as the common interfaces define
    */
    static final class FakeElevators extends RestClient {
        final Map<String, List<Integer>> stops = new TreeMap<>();
        final Map<String, Integer> passengers = new TreeMap<>();
        final Set<String> down = new HashSet<>();
        int capacity = 8;

        FakeElevators(String... ids) {
            for (String id : ids) {
                stops.put(id, new ArrayList<>());
                passengers.put(id, 0);
            }
        }

        /* The elevator from the URL: http://localhost:8001 -> A */
        private String id(String url) {
            int port = Integer.parseInt(url.replaceAll(".*:(\\d+)/.*", "$1"));
            String id = String.valueOf((char) ('A' + port - 8001));
            if (down.contains(id)) {
                throw new RestException(0, null, "No response from " + url);
            }
            return id;
        }

        CommandResponse status(String id) {
            List<Integer> s = stops.get(id);
            return new CommandResponse(id, s.isEmpty() ? ElevatorState.IDLE : ElevatorState.MOVING, 0,
                    s, passengers.get(id), capacity, s.isEmpty() ? ElevatorDirection.NONE : ElevatorDirection.UP);
        }

        @Override
        public <T> T get(String url, Class<T> type) {
            return type.cast(status(id(url)));
        }

        @Override
        public <T> T post(String url, Object body, Class<T> type) {
            String id = id(url);
            if (passengers.get(id) >= capacity) {
                throw new RestException(409, null, "full");
            }
            CommandRequest c = (CommandRequest) body;
            for (int floor : List.of(c.pickupFloor(), c.destinationFloor())) {
                if (!stops.get(id).contains(floor)) {
                    stops.get(id).add(floor);
                }
            }
            passengers.merge(id, 1, Integer::sum);
            return type.cast(status(id));
        }
    }

    private final BuildingConfig config = new BuildingConfig(0, 29, List.of("A", "B", "C"));
    private final FakeElevators elevators = new FakeElevators("A", "B", "C");
    private final CentralControl central = new CentralControl(config,
            new OperationParams(DispatchStrategy.GROUP_BY_DESTINATION, null), "localhost", elevators);

    @Test
    void groupsPassengersGoingToSameFloor() {
        CallResponse first = central.handleCall(new CallRequest(0, 12));
        CallResponse second = central.handleCall(new CallRequest(0, 12));
        CallResponse other = central.handleCall(new CallRequest(0, 25));
        assertEquals("A", first.assignedElevator());
        assertEquals("A", second.assignedElevator());
        assertNotEquals("A", other.assignedElevator());
        assertEquals(Integer.valueOf(2), elevators.passengers.get("A"));
    }

    @Test
    void nearestCarSpreadsPassengersEvenWithSameDestination() {
        central.updateParams(new OperationParams(DispatchStrategy.NEAREST_CAR, null));
        CallResponse first = central.handleCall(new CallRequest(0, 12));
        CallResponse second = central.handleCall(new CallRequest(0, 12));
        assertNotEquals(first.assignedElevator(), second.assignedElevator());
    }

    @Test
    void skipsElevatorThatDoesNotAnswer() {
        elevators.down.add("A");
        assertEquals("B", central.handleCall(new CallRequest(0, 12)).assignedElevator());
        assertEquals(List.of("B", "C"), central.elevators().stream().map(CommandResponse::elevatorId).toList());
    }

    @Test
    void triesNextElevatorWhenChosenIsFull() {
        elevators.capacity = 1;
        central.updateParams(new OperationParams(DispatchStrategy.NEAREST_CAR, null));
        assertEquals("A", central.handleCall(new CallRequest(0, 12)).assignedElevator());
        assertEquals("B", central.handleCall(new CallRequest(0, 12)).assignedElevator());
        assertEquals("C", central.handleCall(new CallRequest(0, 12)).assignedElevator());
        assertThrows(Web.UnavailableException.class, () -> central.handleCall(new CallRequest(0, 12)));
    }

    @Test
    void unavailableWhenNoElevatorAnswers() {
        elevators.down.addAll(List.of("A", "B", "C"));
        assertThrows(Web.UnavailableException.class, () -> central.handleCall(new CallRequest(0, 12)));
        assertThrows(Web.UnavailableException.class, central::elevators);
    }

    @Test
    void missingParamsKeepCurrentValues() {
        central.updateParams(new OperationParams(null, 8));
        assertEquals(DispatchStrategy.GROUP_BY_DESTINATION, central.params().dispatchStrategy());
        assertEquals(Integer.valueOf(8), central.params().maxPassengersPerTrip());
        assertThrows(IllegalArgumentException.class,
                () -> central.updateParams(new OperationParams(null, 0)));
    }

    @Test
    void rejectsFloorOutsideBuilding() {
        assertThrows(CentralControl.FloorOutOfRangeException.class,
                () -> central.handleCall(new CallRequest(0, 30)));
    }

    @Test
    void buildingFromCommandLine() {
        BuildingConfig b = CentralApp.building(30, 4);
        assertEquals(29, b.highestFloor());
        assertEquals(List.of("A", "B", "C", "D"), b.elevators());
        assertThrows(IllegalArgumentException.class, () -> CentralApp.building(2, 4));
        assertThrows(IllegalArgumentException.class, () -> CentralApp.building(30, 1));
    }

    @Test
    void strategyFromCommandLine() {
        assertEquals(DispatchStrategy.NEAREST_CAR, CentralApp.strategy("nearest_car"));
        assertThrows(IllegalArgumentException.class, () -> CentralApp.strategy("fastest"));
    }

    @Test
    void callsOverHttpUseCommonCodes() {
        Javalin app = CentralApp.start(central, 0);
        String url = "http://localhost:" + app.port();
        RestClient client = new RestClient();
        try {
            CallResponse r = client.post(url + "/api/calls", new CallRequest(0, 12), CallResponse.class);
            assertEquals("A", r.assignedElevator());
            CommandResponse[] all = client.get(url + "/api/elevators", CommandResponse[].class);
            assertEquals(3, all.length);

            RestException outside = assertThrows(RestException.class,
                    () -> client.post(url + "/api/calls", new CallRequest(0, 45), CallResponse.class));
            assertEquals(400, outside.status());
            RestException sameFloor = assertThrows(RestException.class, () -> client.post(url + "/api/calls",
                    Map.of("fromFloor", 3, "toFloor", 3), CallResponse.class));
            assertEquals(400, sameFloor.status());

            elevators.down.addAll(List.of("A", "B", "C"));
            RestException none = assertThrows(RestException.class,
                    () -> client.post(url + "/api/calls", new CallRequest(0, 12), CallResponse.class));
            assertEquals(503, none.status());
            assertTrue(none.error() != null && none.error().message().contains("No elevator"));
        } finally {
            app.stop();
        }
    }
}
