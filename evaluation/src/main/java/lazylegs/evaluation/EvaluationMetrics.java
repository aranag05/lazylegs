package lazylegs.evaluation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorState;

/**
 * Follows every passenger through samples of the elevator state and calculates the
 * performance metrics of one scenario. Uses only fields of the common interfaces.
 */
public class EvaluationMetrics {

    private static final class Trip {
        private final String elevator;
        private final int from;
        private final int to;
        private final long requested;
        private final long assigned;
        private Long pickedUp;
        private Long droppedOff;
        private boolean destinationListed;

        private Trip(String elevator, int from, int to, long requested, long assigned) {
            this.elevator = elevator;
            this.from = from;
            this.to = to;
            this.requested = requested;
            this.assigned = assigned;
        }
    }

    private final List<Trip> trips = new ArrayList<>();
    private final Map<String, CommandResponse> previous = new HashMap<>();
    private int rejected;
    private int stops;
    private int floorsTravelled;
    private int failedSamples;
    private long lastBusy;

    /** Registers a passenger that Central assigned to an elevator. */
    public synchronized void accepted(String elevator, int from, int to, long requestedNanos, long assignedNanos) {
        trips.add(new Trip(elevator, from, to, requestedNanos, assignedNanos));
    }

    /** Counts a call that Central did not accept. */
    public synchronized void rejected() {
        rejected++;
    }

    /** Counts a status request that an elevator did not answer. */
    public synchronized void sampleFailed() {
        failedSamples++;
    }

    /**
     * Processes one GET /api/status answer.
     *
     * @param status       the answer
     * @param sampleStart  when the request was sent: samples older than an assignment are ignored for it
     * @param now          when the answer arrived
     */
    public synchronized void observe(CommandResponse status, long sampleStart, long now) {
        CommandResponse before = previous.put(status.elevatorId(), status);
        boolean doorsOpen = status.elevatorState() == ElevatorState.DOORS_OPEN;
        if (before != null) {
            floorsTravelled += Math.abs(status.currentFloor() - before.currentFloor());
        }
        if (doorsOpen && (before == null || before.elevatorState() != ElevatorState.DOORS_OPEN
                || before.currentFloor() != status.currentFloor())) {
            stops++;
        }
        if (!status.nextStops().isEmpty()) {
            lastBusy = now;
        }
        boolean stopped = doorsOpen || status.elevatorState() == ElevatorState.IDLE;
        for (Trip trip : trips) {
            if (!trip.elevator.equals(status.elevatorId()) || trip.assigned > sampleStart
                    || trip.droppedOff != null) {
                continue;
            }
            follow(trip, status, stopped, doorsOpen, now);
        }
    }

    /*
    After an accepted command a floor stays in nextStops until it is served, even if
    the car leaves it between two samples
    */
    private static void follow(Trip trip, CommandResponse status, boolean stopped, boolean doorsOpen, long now) {
        if (trip.pickedUp == null) {
            boolean boarding = doorsOpen && status.currentFloor() == trip.from;
            if (boarding || !status.nextStops().contains(trip.from)) {
                trip.pickedUp = now;
                trip.destinationListed = status.nextStops().contains(trip.to);
            }
            return;
        }
        boolean listed = status.nextStops().contains(trip.to);
        boolean removed = trip.destinationListed && !listed;
        if (removed || stopped && status.currentFloor() == trip.to) {
            trip.droppedOff = now;
        }
        trip.destinationListed = listed;
    }

    /** Accepted passengers that have not arrived yet. */
    public synchronized int unfinished() {
        return (int) trips.stream().filter(t -> t.droppedOff == null).count();
    }

    /** Description of the passengers that have not arrived. */
    public synchronized List<String> unfinishedTrips() {
        return trips.stream().filter(t -> t.droppedOff == null)
                .map(t -> t.from + "->" + t.to + " (" + t.elevator
                        + (t.pickedUp == null ? ", not picked up)" : ", on board)"))
                .toList();
    }

    /** Last time any elevator had a next stop. */
    public synchronized long lastBusyNanos() {
        return lastBusy;
    }

    /** Calculates the results of the scenario that started at startNanos. */
    public synchronized EvaluationReport report(String scenario, String strategy, boolean paramsApplied,
                                                long startNanos) {
        List<Double> wait = new ArrayList<>();
        List<Double> ride = new ArrayList<>();
        List<Double> total = new ArrayList<>();
        Map<String, Integer> perElevator = new TreeMap<>();
        long end = startNanos;
        for (Trip t : trips) {
            perElevator.merge(t.elevator, 1, Integer::sum);
            if (t.pickedUp != null) {
                wait.add(seconds(t.requested, t.pickedUp));
            }
            if (t.droppedOff != null) {
                ride.add(seconds(t.pickedUp, t.droppedOff));
                total.add(seconds(t.requested, t.droppedOff));
                end = Math.max(end, t.droppedOff);
            }
        }
        double duration = seconds(startNanos, end);
        return new EvaluationReport(scenario, strategy, trips.size() + rejected, trips.size(), rejected,
                total.size(), average(wait), percentile(wait, 95), percentile(wait, 100), average(ride),
                average(total), percentile(total, 95), duration,
                duration == 0 ? 0 : total.size() * 60.0 / duration,
                stops, floorsTravelled, perElevator, paramsApplied, failedSamples);
    }

    private static double seconds(long from, long to) {
        return Math.max(0, to - from) / 1e9;
    }

    static double average(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    /** Nearest rank percentile; 100 gives the maximum. */
    static double percentile(List<Double> values, int percent) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int rank = (int) Math.ceil(percent / 100.0 * sorted.size());
        return sorted.get(Math.max(1, rank) - 1);
    }
}
