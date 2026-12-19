package lazylegs.central;

import java.util.Comparator;
import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;

/*
Destination dispatch algorithm (GROUP_BY_DESTINATION): the passenger enters the
destination before boarding, so central groups passengers going to the same floors
into the same elevator and the elevators make fewer stops

The cost of each elevator is counted in floors:
- the floors it travels until it reaches the passenger
- STOP_PENALTY for every stop before the pickup and during the passenger's trip
- STOP_PENALTY for every new stop, if the elevator already has other passengers
  or stops (a new stop delays them)
- FULL_PENALTY if its passengers (inside and waiting) have reached its capacity
  or maxPassengersPerTrip, so we never group more people than fit
The lowest cost wins; on a tie, the elevator with fewer new stops, then the first letter
*/
public class DestinationDispatcher implements Dispatcher {

    /* Cost of one stop in floors: doors 3 s and slowing down, about 2 floors of 1.5 s */
    public static final int STOP_PENALTY = 3;

    /* Cost of a full elevator: it is chosen only if every elevator is full */
    public static final int FULL_PENALTY = 1000;

    /* Passengers per trip when no other limit is set (same as the default capacity) */
    public static final int DEFAULT_MAX_PASSENGERS = 8;

    private final int maxPassengersPerTrip;

    /* Uses the default limit of passengers per trip */
    public DestinationDispatcher() {
        this(null);
    }

    /* maxPassengersPerTrip: passengers per trip, or null for the default */
    public DestinationDispatcher(Integer maxPassengersPerTrip) {
        this.maxPassengersPerTrip = maxPassengersPerTrip != null
                ? maxPassengersPerTrip : DEFAULT_MAX_PASSENGERS;
    }

    @Override
    public String assign(CallRequest request, List<CommandResponse> elevators) {
        Comparator<CommandResponse> order = Comparator
                .comparingInt((CommandResponse s) -> cost(s, request))
                .thenComparingInt(s -> TravelEstimate.newStops(s, request))
                .thenComparing(CommandResponse::elevatorId);
        return elevators.stream().min(order).orElseThrow().elevatorId();
    }

    /* Cost of giving request r to elevator s, in floors */
    int cost(CommandResponse s, CallRequest r) {
        int source = r.fromFloor();
        int destination = r.toFloor();
        int cost = TravelEstimate.floorsToReach(s, source)
                + STOP_PENALTY * TravelEstimate.stopsBefore(s, source)
                + STOP_PENALTY * TravelEstimate.stopsBetween(s, source, destination);
        if (TravelEstimate.isBusy(s)) {
            cost += STOP_PENALTY * TravelEstimate.newStops(s, r);
        }
        if (s.passengers() >= Math.min(maxPassengersPerTrip, s.capacity())) {
            cost += FULL_PENALTY;
        }
        return cost;
    }
}
