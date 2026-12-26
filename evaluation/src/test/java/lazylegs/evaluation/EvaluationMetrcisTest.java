package lazylegs.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorDirection;
import lazylegs.common.ElevatorState;
import org.junit.jupiter.api.Test;

class EvaluationMetricsTest {

    private static final long SECOND = 1_000_000_000L;
    private final EvaluationMetrics metrics = new EvaluationMetrics();

    private void sample(long second, ElevatorState state, int floor, Integer... stops) {
        metrics.observe(new CommandResponse("A", state, floor, List.of(stops), 1, 8, ElevatorDirection.NONE),
                second * SECOND, second * SECOND);
    }

    private EvaluationReport report() {
        return metrics.report("test", "any", false, 0);
    }

    @Test
    void measuresWaitRideAndTotal() {
        metrics.accepted("A", 2, 5, 0, 0);
        sample(1, ElevatorState.MOVING, 1, 2, 5);
        sample(3, ElevatorState.DOORS_OPEN, 2, 5);
        sample(9, ElevatorState.DOORS_OPEN, 5);
        assertEquals(3, report().avgWaitSeconds(), 1e-9);
        assertEquals(6, report().avgRideSeconds(), 1e-9);
        assertEquals(9, report().avgTotalSeconds(), 1e-9);
        assertEquals(2, report().totalStops());
        assertEquals(4, report().floorsTravelled());
    }

    @Test
    void passingAFloorIsNotAnArrival() {
        metrics.accepted("A", 0, 3, 0, 0);
        sample(1, ElevatorState.MOVING, 0, 8);
        sample(2, ElevatorState.MOVING, 3, 8);
        assertEquals(1, metrics.unfinished());
    }

    @Test
    void countsPassengerWhenCarLeftBetweenSamples() {
        metrics.accepted("A", 0, 3, 0, 0);
        sample(1, ElevatorState.MOVING, 1, 3);
        sample(2, ElevatorState.MOVING, 4, 8);
        assertEquals(0, metrics.unfinished());
    }

    @Test
    void ignoresSamplesOlderThanTheAssignment() {
        metrics.accepted("A", 0, 3, 0, 2 * SECOND);
        sample(1, ElevatorState.IDLE, 0);
        assertEquals(List.of("0->3 (A, not picked up)"), metrics.unfinishedTrips());
    }

    @Test
    void percentileUsesNearestRank() {
        assertEquals(4, EvaluationMetrics.percentile(List.of(4.0, 1.0, 3.0, 2.0), 95));
        assertEquals(2, EvaluationMetrics.percentile(List.of(4.0, 1.0, 3.0, 2.0), 50));
        assertEquals(0, EvaluationMetrics.percentile(List.of(), 95));
    }
}
