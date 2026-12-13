package lazylegs.central;

import java.util.Comparator;
import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;

/**
 * Κλασικός αλγόριθμος (NEAREST_CAR): στέλνει τον ανελκυστήρα που θα φτάσει πρώτος
 * στον όροφο του επιβάτη, χωρίς να λαμβάνει υπόψη τον προορισμό.
 * Είναι το σημείο αναφοράς για τη σύγκριση στην αξιολόγηση.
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
