package lazylegs;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

// Central controller that communicates with all Elevator servers via HTTP
public class CentralControl {
    private final int numElevators;
    private final int minFloor;
    private final int maxFloor;
    private final HttpClient client;

    public CentralControl(int numElevators, int minFloor, int maxFloor) {
        this.numElevators = numElevators;
        this.minFloor = minFloor;
        this.maxFloor = maxFloor;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    // Calls GET /api/status on every elevator (ports 8001, 8002, ...)
    // Returns a JSON array string, or null if no elevator responds
    public String getAllElevatorsJson() {
        List<String> responses = new ArrayList<>();

        for (int i = 0; i < numElevators; i++) {
            int port = 8001 + i;
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:" + port + "/api/status"))
                        .GET()
                        .build();

                HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    responses.add(res.body());
                }
            } catch (Exception ignored) {
                // Skip elevators that are offline
            }
        }

        if (responses.isEmpty()) {
            return null;
        }
        return "[" + String.join(", ", responses) + "]";
    }

    // Finds the closest available elevator and sends POST /api/commands to it
    public String assignElevator(PassengerRequest request) {
        int from = request.getSourceFloor();
        int to = request.getDestinationFloor();

        if (from < minFloor || from > maxFloor || to < minFloor || to > maxFloor) {
            throw new IllegalArgumentException("Floor out of range");
        }

        String bestId = null;
        int bestPort = -1;
        int minDistance = Integer.MAX_VALUE;

        // Check each elevator's status to pick the closest available one
        for (int i = 0; i < numElevators; i++) {
            int port = 8001 + i;
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:" + port + "/api/status"))
                        .GET()
                        .build();

                HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    String json = res.body();
                    int currentFloor = CommandsHandler.getJsonInt(json, "currentFloor");
                    int passengers = CommandsHandler.getJsonInt(json, "passengers");
                    int capacity = CommandsHandler.getJsonInt(json, "capacity");
                    boolean isMaintenance = json.contains("\"MAINTENANCE\"");

                    if (!isMaintenance && passengers < capacity) {
                        int distance = Math.abs(currentFloor - from);
                        if (distance < minDistance) {
                            minDistance = distance;
                            bestPort = port;
                            bestId = String.valueOf((char) ('A' + i));
                        }
                    }
                }
            } catch (Exception ignored) {
                // Skip offline elevator
            }
        }

        if (bestId == null) {
            return null; // No elevator available (503)
        }

        // Send POST /api/commands to the chosen elevator
        try {
            String cmdJson = "{\"pickupFloor\": " + from + ", \"destinationFloor\": " + to + "}";
            HttpRequest cmdReq = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:" + bestPort + "/api/commands"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(cmdJson))
                    .build();

            HttpResponse<String> cmdRes = client.send(cmdReq, HttpResponse.BodyHandlers.ofString());
            if (cmdRes.statusCode() == 201) {
                return bestId;
            } else {
                return "ERROR"; // Elevator returned an error (502)
            }
        } catch (Exception e) {
            return null; // Elevator stopped responding (503)
        }
    }
}