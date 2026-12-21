package lazylegs.central;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lazylegs.common.ApiError;
import lazylegs.common.BuildingConfig;
import lazylegs.common.CallRequest;
import lazylegs.common.CallResponse;
import lazylegs.common.CommandRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.ElevatorIds;
import lazylegs.common.OperationParams;
import lazylegs.common.RestClient;
import lazylegs.common.RestException;
import lazylegs.common.Web;

/*
Central control system: for every passenger call it asks all elevators for their state
(GET /api/status), chooses one with the dispatch algorithm and sends it the passenger
(POST /api/commands). Elevators do not register: each one runs on port
8001 + the position of its letter
*/
public class CentralControl {

    private final BuildingConfig config;
    private final RestClient client;
    private final Map<String, String> elevatorUrls = new LinkedHashMap<>();
    private volatile OperationParams params;
    private volatile Dispatcher dispatcher;

    /*
    config:       the building configuration
    params:       the starting operation params (dispatch strategy etc.)
    elevatorHost: the computer where the elevators run, e.g. localhost
    client:       used for the calls to the elevators
    */
    public CentralControl(BuildingConfig config, OperationParams params, String elevatorHost,
                          RestClient client) {
        this.config = config;
        this.client = client;
        for (String id : config.elevators()) {
            elevatorUrls.put(id, ElevatorIds.url(elevatorHost, id));
        }
        this.params = new OperationParams(DispatchStrategy.GROUP_BY_DESTINATION, null);
        updateParams(params);
    }

    /* The building configuration */
    public BuildingConfig config() {
        return config;
    }

    /*
    Changes the operation params (PUT /api/config). Missing fields (null) keep their
    current value. A new strategy applies from the next call
    */
    public synchronized BuildingConfig updateParams(OperationParams changes) {
        Integer max = changes.maxPassengersPerTrip() != null
                ? changes.maxPassengersPerTrip() : params.maxPassengersPerTrip();
        if (max != null && max < 1) {
            throw new IllegalArgumentException("maxPassengersPerTrip must be >= 1, got: " + max);
        }
        DispatchStrategy strategy = changes.dispatchStrategy() != null
                ? changes.dispatchStrategy() : params.dispatchStrategy();
        this.params = new OperationParams(strategy, max);
        this.dispatcher = Dispatcher.of(params);
        System.out.println("[central] Dispatch strategy " + strategy
                + (max != null ? ", max " + max + " passengers per trip" : ""));
        return config;
    }

    /* The current operation params */
    public OperationParams params() {
        return params;
    }

    /*
    New passenger call (POST /api/calls): checks the floors, assigns an elevator and sends
    it the command. The assignment happens once, when the call arrives. If the chosen
    elevator refuses (409, full) or does not answer, the next best one is tried.
    It is synchronized so that two calls at the same time see each other's assignment
    Throws Web.UnavailableException (503) if no elevator can take the passenger
    Throws RestException (502) if an elevator answered with another error
    */
    public synchronized CallResponse handleCall(CallRequest call) {
        requireFloor(call.fromFloor());
        requireFloor(call.toFloor());
        List<CommandResponse> candidates = statuses();
        CommandRequest command = new CommandRequest(call.fromFloor(), call.toFloor());
        while (!candidates.isEmpty()) {
            String chosen = dispatcher.assign(call, candidates);
            try {
                client.post(elevatorUrls.get(chosen) + "/api/commands", command, CommandResponse.class);
                return new CallResponse(chosen);
            } catch (RestException e) {
                if (e.status() != 0 && e.status() != 409) {
                    throw e;
                }
                System.out.println("[central] Elevator " + chosen + " did not take the passenger: "
                        + e.getMessage());
                candidates.removeIf(s -> s.elevatorId().equals(chosen));
            }
        }
        throw new Web.UnavailableException("No elevator available for " + call.fromFloor() + " -> "
                + call.toFloor());
    }

    /*
    The state of every elevator that answers (GET /api/elevators, for the displays)
    Throws Web.UnavailableException (503) if none of them answers
    */
    public List<CommandResponse> elevators() {
        List<CommandResponse> result = statuses();
        if (result.isEmpty()) {
            throw new Web.UnavailableException("No elevator is responding");
        }
        return result;
    }

    /* Asks every elevator for its state; elevators that do not answer are left out */
    private List<CommandResponse> statuses() {
        List<CommandResponse> result = new ArrayList<>();
        for (Map.Entry<String, String> e : elevatorUrls.entrySet()) {
            try {
                CommandResponse status = client.get(e.getValue() + "/api/status", CommandResponse.class);
                if (status != null && status.elevatorId().equals(e.getKey())) {
                    result.add(status);
                } else {
                    System.out.println("[central] " + e.getValue() + " is not elevator " + e.getKey());
                }
            } catch (RestException | IllegalArgumentException ex) {
                System.out.println("[central] Elevator " + e.getKey() + " not available: " + ex.getMessage());
            }
        }
        return result;
    }

    private void requireFloor(int floor) {
        if (!config.hasFloor(floor)) {
            throw new FloorOutOfRangeException(new ApiError("FLOOR_OUT_OF_RANGE",
                    "Floor " + floor + " does not exist (" + config.lowestFloor() + "-"
                            + config.highestFloor() + ")"));
        }
    }

    /* Error 400 with code FLOOR_OUT_OF_RANGE */
    public static class FloorOutOfRangeException extends RuntimeException {

        private static final long serialVersionUID = 1L;
        private final transient ApiError error;

        /* error: the error body */
        public FloorOutOfRangeException(ApiError error) {
            super(error.message());
            this.error = error;
        }

        /* The error body */
        public ApiError error() {
            return error;
        }
    }
}
