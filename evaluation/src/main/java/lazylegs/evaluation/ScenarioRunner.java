package lazylegs.evaluation;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import lazylegs.common.CallRequest;
import lazylegs.common.CallResponse;
import lazylegs.common.Passenger;
import lazylegs.common.RestClient;
import lazylegs.common.RestException;
import lazylegs.common.Scenario;

/** Executes passenger requests against the running Central REST API. */
public class ScenarioRunner {

    private final Scenario scenario;
    private final String centralUrl;
    private final EvaluationMetrics metrics;
    private final RestClient client = new RestClient();

    /** Creates a runner for the supplied scenario and Central URL. */
    public ScenarioRunner(Scenario scenario, String centralUrl, EvaluationMetrics metrics) {
        this.scenario = scenario;
        this.centralUrl = centralUrl.endsWith("/")
                ? centralUrl.substring(0, centralUrl.length() - 1) : centralUrl;
        this.metrics = metrics;
    }

    /** Sends all passenger calls according to their relative simulation times. */
    public void run() throws InterruptedException {
        scenario.passengers().forEach(ScenarioRunner::validatePassenger);
        List<Passenger> passengers = scenario.passengers().stream()
                .sorted(Comparator.comparing(Passenger::atSecond)).toList();
        long scenarioStartNanos = System.nanoTime();
        int accepted = 0;
        int rejected = 0;
        System.out.println("\nScenario: " + scenario.name());
        System.out.println("Passenger requests: " + passengers.size());
        System.out.println("Central: " + centralUrl);
        System.out.println("Starting scenario...\n");

        for (Passenger passenger : passengers) {
            long targetMillis = Math.round(passenger.atSecond() * 1000.0);
            long elapsedMillis = (System.nanoTime() - scenarioStartNanos) / 1_000_000L;
            long delay = targetMillis - elapsedMillis;
            if (delay > 0) {
                Thread.sleep(delay);
            }
            Instant requestedAt = Instant.now();
            metrics.passengerRequested(passenger.fromFloor(), passenger.toFloor(), requestedAt);
            try {
                CallResponse response = client.post(centralUrl + "/api/calls",
                        new CallRequest(passenger.fromFloor(), passenger.toFloor()), CallResponse.class);
                accepted++;
                System.out.printf("[accepted] %d -> %d | elevator %s | t=%.1fs%n",
                        passenger.fromFloor(), passenger.toFloor(), response.assignedElevator(),
                        passenger.atSecond());
            } catch (RestException | IllegalArgumentException e) {
                metrics.passengerRejected(passenger.fromFloor(), passenger.toFloor(), requestedAt);
                rejected++;
                System.err.printf("[rejected] %d -> %d | %s%n",
                        passenger.fromFloor(), passenger.toFloor(), e.getMessage());
            }
        }
        System.out.println("\nScenario requests submitted.");
        System.out.println("Accepted: " + accepted + " | Rejected: " + rejected);
        System.out.println("Waiting for elevator events before final evaluation...");
    }


    private static void validatePassenger(Passenger passenger) {
        if (passenger == null || passenger.atSecond() == null || !Double.isFinite(passenger.atSecond())
                || passenger.atSecond() < 0
                || passenger.fromFloor() == null || passenger.toFloor() == null
                || passenger.fromFloor().equals(passenger.toFloor())) {
            throw new IllegalArgumentException("Invalid passenger entry: " + passenger);
        }
    }
}
