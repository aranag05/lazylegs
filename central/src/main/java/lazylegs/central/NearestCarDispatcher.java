package lazylegs.central;

import java.util.Comparator;
import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;

/*
 Classic algorithm (NEAREST_CAR): sends the elevator that will arrive first
 at the passenger's floor, without taking destination into consideration
 It is used in evaluation for comparison
 */
public class NearestCarDispatcher implements Dispatcher {

    @Override
    public String assign(CallRequest request, List<CommandResponse> elevators) {
        Comparator<CommandResponse> order = Comparator
                .comparingInt((CommandResponse s) ->
                        TravelEstimate.floorsToReach(s, request.fromFloor()))
                .thenComparingInt(s -> s.nextStops().size())
                .thenComparing(CommandResponse::elevatorId);
        return elevators.stream().min(order).orElseThrow().elevatorId();
    }
}
