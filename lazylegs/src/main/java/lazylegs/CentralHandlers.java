package lazylegs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

// Handles POST /api/calls (UI sends fromFloor and toFloor to Central)
class CallsHandler implements HttpHandler {
    private final CentralControl central;

    public CallsHandler(CentralControl central) {
        this.central = central;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        try {
            // Read request JSON: {"fromFloor": 0, "toFloor": 7}
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int fromFloor = CommandsHandler.getJsonInt(body, "fromFloor");
            int toFloor = CommandsHandler.getJsonInt(body, "toFloor");

            // Check that fromFloor != toFloor using PassengerRequest
            PassengerRequest request = new PassengerRequest(fromFloor, toFloor);

            String assignedElevator = central.assignElevator(request);

            if (assignedElevator == null) {
                // 503 Service Unavailable: no elevator is responding or available
                StatusHandler.sendResponse(exchange, 503, "{\"error\": \"No elevator available\"}");
            } else if ("ERROR".equals(assignedElevator)) {
                // 502 Bad Gateway: elevator server returned an error
                StatusHandler.sendResponse(exchange, 502, "{\"error\": \"Elevator rejected command\"}");
            } else {
                // 201 Created: return assigned elevator letter
                String responseJson = "{\"assignedElevator\": \"" + assignedElevator + "\"}";
                StatusHandler.sendResponse(exchange, 201, responseJson);
            }

        } catch (IllegalArgumentException e) {
            // 400 Bad Request: floor out of range or same floor
            StatusHandler.sendResponse(exchange, 400, "{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
}

// Handles GET /api/elevators (returns JSON array of all responding elevators)
class ElevatorsHandler implements HttpHandler {
    private final CentralControl central;

    public ElevatorsHandler(CentralControl central) {
        this.central = central;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String elevatorsJsonArray = central.getAllElevatorsJson();

        if (elevatorsJsonArray == null) {
            // 503 Service Unavailable: none of the elevator servers responded
            StatusHandler.sendResponse(exchange, 503, "{\"error\": \"No elevators responding\"}");
            return;
        }

        // 200 OK
        StatusHandler.sendResponse(exchange, 200, elevatorsJsonArray);
    }
}