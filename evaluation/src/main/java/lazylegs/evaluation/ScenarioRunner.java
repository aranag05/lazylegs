package lazylegs.evaluation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import lazylegs.common.CallRequest;
import lazylegs.common.CallResponse;
import lazylegs.common.CommandResponse;
import lazylegs.common.ElevatorIds;
import lazylegs.common.Passenger;
import lazylegs.common.RestClient;
import lazylegs.common.RestException;
import lazylegs.common.Scenario;

/**
 * Executes one scenario: sends the passenger calls to Central and samples the elevators
 * (GET /api/status) until every accepted passenger has arrived.
 */
public class ScenarioRunner {

    /** After this long with no elevator having stops, waiting passengers will never be served. */
    private static final long STALL_NANOS = TimeUnit.SECONDS.toNanos(5);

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

    /** Runs the scenario and returns its results. */
    public EvaluationReport run(String strategy, String elevatorHost, int pollMillis, int timeoutSeconds)
            throws InterruptedException {
        scenario.passengers().forEach(ScenarioRunner::validatePassenger);
        List<Passenger> passengers = scenario.passengers().stream()
                .sorted(Comparator.comparing(Passenger::atSecond)).toList();
        Map<String, String> elevators = discoverIdleElevators(elevatorHost);
        boolean paramsApplied = applyElevatorParams(elevators);

        System.out.println("\nScenario: " + scenario.name() + " | strategy: " + strategy
                + " | requests: " + passengers.size() + " | elevators: " + elevators.keySet());

        ScheduledExecutorService poller = Executors.newSingleThreadScheduledExecutor();
        long start = System.nanoTime();
        try {
            poller.scheduleWithFixedDelay(() -> sample(elevators), 0, pollMillis, TimeUnit.MILLISECONDS);
            for (Passenger passenger : passengers) {
                long delay = start + Math.round(passenger.atSecond() * 1e9) - System.nanoTime();
                if (delay > 0) {
                    TimeUnit.NANOSECONDS.sleep(delay);
                }
                submit(passenger);
            }
            waitForArrivals(timeoutSeconds, pollMillis);
        } finally {
            poller.shutdownNow();
            poller.awaitTermination(5, TimeUnit.SECONDS);
        }
        return metrics.report(scenario.name(), strategy, paramsApplied, start);
    }

    private Map<String, String> discoverIdleElevators(String host) {
        CommandResponse[] statuses = client.get(centralUrl + "/api/elevators", CommandResponse[].class);
        if (statuses == null || statuses.length == 0) {
            throw new IllegalStateException("Central reports no elevators");
        }
        Map<String, String> urls = new LinkedHashMap<>();
        for (CommandResponse s : statuses) {
            if (s.passengers() > 0 || !s.nextStops().isEmpty()) {
                throw new IllegalStateException("Elevator " + s.elevatorId() + " still has passengers or stops."
                        + " Wait for it to finish, or restart it, so that the results are not affected.");
            }
            urls.put(s.elevatorId(), ElevatorIds.url(host, s.elevatorId()));
        }
        return urls;
    }

    /** PUT /api/params is a LazyLegs extension; elevators without it keep their own settings. */
    private boolean applyElevatorParams(Map<String, String> elevators) {
        if (scenario.elevatorParams() == null) {
            return false;
        }
        try {
            for (String url : elevators.values()) {
                client.put(url + "/api/params", scenario.elevatorParams(), null);
            }
            return true;
        } catch (RestException e) {
            System.out.println("[warning] elevatorParams of the scenario were NOT applied (" + e.getMessage() + ")");
            return false;
        }
    }

    private void sample(Map<String, String> elevators) {
        elevators.forEach((id, url) -> {
            long sampleStart = System.nanoTime();
            try {
                CommandResponse status = client.get(url + "/api/status", CommandResponse.class);
                if (status != null && status.elevatorId().equals(id)) {
                    metrics.observe(status, sampleStart, System.nanoTime());
                }
            } catch (RestException | IllegalArgumentException e) {
                metrics.sampleFailed();
            }
        });
    }

    private void submit(Passenger passenger) {
        long requestedAt = System.nanoTime();
        try {
            CallResponse response = client.post(centralUrl + "/api/calls",
                    new CallRequest(passenger.fromFloor(), passenger.toFloor()), CallResponse.class);
            if (response == null) {
                throw new IllegalArgumentException("Empty answer from Central");
            }
            metrics.accepted(response.assignedElevator(), passenger.fromFloor(), passenger.toFloor(),
                    requestedAt, System.nanoTime());
            System.out.printf("[accepted] %d -> %d | elevator %s%n",
                    passenger.fromFloor(), passenger.toFloor(), response.assignedElevator());
        } catch (RestException | IllegalArgumentException e) {
            metrics.rejected();
            System.out.printf("[rejected] %d -> %d | %s%n",
                    passenger.fromFloor(), passenger.toFloor(), e.getMessage());
        }
    }

    private void waitForArrivals(int timeoutSeconds, int pollMillis) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeoutSeconds);
        long lastSubmitted = System.nanoTime();
        System.out.println("All calls sent, waiting for the passengers to arrive...");
        while (metrics.unfinished() > 0 && System.nanoTime() < deadline) {
            if (System.nanoTime() - Math.max(lastSubmitted, metrics.lastBusyNanos()) > STALL_NANOS) {
                System.out.println("[warning] All elevators stopped but passengers are still waiting");
                break;
            }
            Thread.sleep(pollMillis);
        }
        List<String> left = new ArrayList<>(metrics.unfinishedTrips());
        if (!left.isEmpty()) {
            System.out.println("[warning] Not served: " + String.join(", ", left));
        }
    }


    /*

    private static void validatePassenger(Passenger passenger) {
        if (passenger == null || passenger.atSecond() == null || !Double.isFinite(passenger.atSecond())
                || passenger.atSecond() < 0
                || passenger.fromFloor() == null || passenger.toFloor() == null
                || passenger.fromFloor().equals(passenger.toFloor())) {
            throw new IllegalArgumentException("Invalid passenger entry: " + passenger);
        }
    }

    */
}
