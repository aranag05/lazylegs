package lazylegs.central;

import static lazylegs.central.TravelEstimateTest.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;
import lazylegs.common.OperationParams;
import org.junit.jupiter.api.Test;

class DispatcherTest {

    private final Dispatcher nearest = new NearestCarDispatcher();
    private final Dispatcher destination = new DestinationDispatcher();

    @Test
    void nearestPicksClosestIdleElevator() {
        List<CommandResponse> fleet = List.of(
                at("A", 0, ElevatorDirection.NONE), at("B", 9, ElevatorDirection.NONE),
                at("C", 20, ElevatorDirection.NONE));
        assertEquals("B", nearest.assign(new CallRequest(10, 0), fleet));
    }

    @Test
    void nearestPrefersElevatorComingTowardsPassenger() {
        // Ο A είναι πιο κοντά, αλλά απομακρύνεται προς τον 25ο· ο B έρχεται.
        List<CommandResponse> fleet = List.of(
                at("A", 12, ElevatorDirection.UP, 25), at("B", 4, ElevatorDirection.UP, 15));
        assertEquals("B", nearest.assign(new CallRequest(10, 0), fleet));
    }

    @Test
    void tieGoesToFirstLetter() {
        List<CommandResponse> fleet = List.of(at("B", 0, ElevatorDirection.NONE), at("A", 0, ElevatorDirection.NONE));
        assertEquals("A", nearest.assign(new CallRequest(0, 5), fleet));
        assertEquals("A", destination.assign(new CallRequest(0, 5), fleet));
    }

    @Test
    void destinationGroupsPassengersWithSameDestination() {
        // A already goes 0 -> 12. A second passenger 0 -> 12 joins it, with no new stop.
        List<CommandResponse> fleet = List.of(
                at("A", 0, ElevatorDirection.UP, 0, 12), at("B", 0, ElevatorDirection.NONE));
        assertEquals("A", destination.assign(new CallRequest(0, 12), fleet));
    }

    @Test
    void destinationSendsOtherDestinationToFreeElevator() {
        // 0 -> 20 would add a stop to A; B is free on the ground floor.
        List<CommandResponse> fleet = List.of(
                at("A", 0, ElevatorDirection.UP, 0, 12), at("B", 0, ElevatorDirection.NONE));
        assertEquals("B", destination.assign(new CallRequest(0, 20), fleet));
    }

    @Test
    void nearestIgnoresDestinationAndMixesPassengers() {
        // Ο κλασικός δεν κοιτάζει τον προορισμό: σε ίση απόσταση διαλέγει τον B (λιγότερες
        // στάσεις), άρα δύο επιβάτες για τον 12ο μοιράζονται σε δύο ανελκυστήρες.
        List<CommandResponse> fleet = List.of(
                at("A", 0, ElevatorDirection.UP, 0, 12), at("B", 0, ElevatorDirection.NONE));
        assertEquals("B", nearest.assign(new CallRequest(0, 12), fleet));
    }

    @Test
    void destinationBoardsPassengerIntoElevatorWithOpenDoors() {
        // A is on the ground floor with its doors open and goes to the 12th.
        CommandResponse open = new CommandResponse("A", ElevatorState.DOORS_OPEN, 0, List.of(12), 1, 8,
                ElevatorDirection.UP);
        assertEquals("A", destination.assign(new CallRequest(0, 12),
                List.of(open, at("B", 0, ElevatorDirection.NONE))));
    }

    @Test
    void destinationAvoidsFullElevator() {
        Dispatcher limited = new DestinationDispatcher(2);
        CommandResponse full = new CommandResponse("A", ElevatorState.DOORS_OPEN, 0, List.of(0, 12), 2, 8,
                ElevatorDirection.UP);
        assertEquals("B", limited.assign(new CallRequest(0, 12),
                List.of(full, at("B", 15, ElevatorDirection.NONE))));
    }

    @Test
    void destinationStopsGroupingWhenTripIsFull() {
        // A already has 8 passengers for the 12th (as many as fit); the 9th goes to B.
        CommandResponse loaded = new CommandResponse("A", ElevatorState.MOVING, 0, List.of(0, 12), 8, 8,
                ElevatorDirection.UP);
        assertEquals("B", destination.assign(new CallRequest(0, 12),
                List.of(loaded, at("B", 6, ElevatorDirection.NONE))));
    }

    @Test
    void destinationRespectsSmallerCapacityOfElevator() {
        // The trip limit is 8, but A only fits 4 and already has 4.
        CommandResponse small = new CommandResponse("A", ElevatorState.MOVING, 0, List.of(0, 12), 4, 4,
                ElevatorDirection.UP);
        assertEquals("B", destination.assign(new CallRequest(0, 12),
                List.of(small, at("B", 6, ElevatorDirection.NONE))));
    }

    @Test
    void strategyChoosesImplementation() {
        assertInstanceOf(NearestCarDispatcher.class,
                Dispatcher.of(new OperationParams(DispatchStrategy.NEAREST_CAR, null)));
        assertInstanceOf(DestinationDispatcher.class,
                Dispatcher.of(new OperationParams(DispatchStrategy.GROUP_BY_DESTINATION, 8)));
        assertInstanceOf(DestinationDispatcher.class,
                Dispatcher.of(new OperationParams(null, null)));
    }
}
