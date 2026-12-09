package lazylegs.central;

import static lazylegs.central.TravelEstimateTest.at;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import lazylegs.common.CallRequest;
import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorDirection;
import org.junit.jupiter.api.Test;

class DispatcherTest {

    private final Dispatcher nearest = new NearestCarDispatcher();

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
    }

    @Test
    void nearestIgnoresDestinationAndMixesPassengers() {
        // Ο κλασικός δεν κοιτάζει τον προορισμό: σε ίση απόσταση διαλέγει τον B (λιγότερες
        // στάσεις), άρα δύο επιβάτες για τον 12ο μοιράζονται σε δύο ανελκυστήρες.
        List<CommandResponse> fleet = List.of(
                at("A", 0, ElevatorDirection.UP, 0, 12), at("B", 0, ElevatorDirection.NONE));
        assertEquals("B", nearest.assign(new CallRequest(0, 12), fleet));
    }
}
