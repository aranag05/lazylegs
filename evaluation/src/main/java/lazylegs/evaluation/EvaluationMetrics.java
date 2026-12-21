package lazylegs.evaluation;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

import lazylegs.common.ElevatorEvent;
import lazylegs.common.EventType;

/** Collects elevator events and calculates performance metrics for one scenario. */
public class EvaluationMetrics {

    private final Map<String, Queue<Instant>> waiting = new HashMap<>();
    private final Map<String, Queue<Instant>> onboard = new HashMap<>();
    private double totalWaitSeconds;
    private double maxWaitSeconds;
    private double totalTravelSeconds;
    private int pickedUp;
    private int completed;
    private int stops;

    /** Registers a passenger request at the time it was submitted to Central. */
    public synchronized void passengerRequested(int from, int to, Instant requestedAt) {
        waiting.computeIfAbsent(key(from, to), ignored -> new ArrayDeque<>()).add(requestedAt);
    }

    /** Removes a request that Central rejected. */
    public synchronized void passengerRejected(int from, int to, Instant requestedAt) {
        Queue<Instant> requests = waiting.get(key(from, to));
        if (requests != null) {
            requests.remove(requestedAt);
        }
    }

    /** Processes an event sent by an elevator. */
    public synchronized void accept(ElevatorEvent event) {
        String key = key(event.pickupFloor() == null ? -1 : event.pickupFloor(),
                event.destinationFloor() == null ? -1 : event.destinationFloor());
        if (event.type() == null || event.timestamp() == null) {
            throw new IllegalArgumentException("Event type and timestamp are required");
        }
        if (event.type() == EventType.ARRIVED) {
            stops++;
        } else if (event.type() == EventType.PICKUP) {
            Queue<Instant> requests = waiting.get(key);
            if (requests != null && !requests.isEmpty()) {
                Instant requestedAt = requests.remove();
                double wait = secondsBetween(requestedAt, event.timestamp());
                totalWaitSeconds += wait;
                pickedUp++;
                maxWaitSeconds = Math.max(maxWaitSeconds, wait);
                onboard.computeIfAbsent(key, ignored -> new ArrayDeque<>()).add(event.timestamp());
            }
        } else if (event.type() == EventType.DROPOFF) {
            Queue<Instant> pickups = onboard.get(key);
            if (pickups != null && !pickups.isEmpty()) {
                totalTravelSeconds += secondsBetween(pickups.remove(), event.timestamp());
                completed++;
            }
        }
    }

    /** Number of passengers successfully dropped off. */
    public synchronized int completed() {
        return completed;
    }

    /** Number of observed arrival events. */
    public synchronized int stops() {
        return stops;
    }

    /** Average waiting time in seconds. */
    public synchronized double averageWait() {
        return pickedUp == 0 ? 0.0 : totalWaitSeconds / pickedUp;
    }

    /** Maximum observed waiting time in seconds. */
    public synchronized double maxWait() {
        return maxWaitSeconds;
    }

    /** Average ride time in seconds. */
    public synchronized double averageTravel() {
        return completed == 0 ? 0.0 : totalTravelSeconds / completed;
    }

    private static double secondsBetween(Instant start, Instant end) {
        return Math.max(0.0, Duration.between(start, end).toNanos() / 1_000_000_000.0);
    }

    private static String key(int from, int to) {
        return from + "->" + to;
    }
}
