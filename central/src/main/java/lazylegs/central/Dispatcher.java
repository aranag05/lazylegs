package lazylegs.central;

import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.OperationParams;

/*
 Dispatcher Algorithm (μοτίβο Strategy): Chooses which elevator completes each request
 {@link CentralControl} does not change when the algorithm changes
 */
public interface Dispatcher {

    /**
     * Επιστρέφει το γράμμα του ανελκυστήρα που θα εξυπηρετήσει το αίτημα.
     *
     * @param request   το αίτημα του επιβάτη
     * @param elevators η τρέχουσα κατάσταση κάθε υποψήφιου ανελκυστήρα (τουλάχιστον ένας)
     */
    String assign(CallRequest request, List<CommandResponse> elevators);

    /* Creates the algorithm that matches the operation params */
    static Dispatcher of(OperationParams params) {
        if (params.dispatchStrategy() == DispatchStrategy.NEAREST_CAR) {
            return new NearestCarDispatcher();
        }
        return new DestinationDispatcher(params.maxPassengersPerTrip());
    }
}
