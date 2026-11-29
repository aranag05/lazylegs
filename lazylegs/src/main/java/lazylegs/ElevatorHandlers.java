package lazylegs;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

// Handles GET /api/status (returns the elevator's current state as JSON)
class StatusHandler implements HttpHandler {
    private final ElevatorController controller;

    public StatusHandler(ElevatorController controller) {
        this.controller = controller;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        String json = controller.getStatusJson();
        sendResponse(exchange, 200, json);
    }

    // Helper method to send a JSON response
    public static void sendResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}

// Handles POST /api/commands (receives pickupFloor and destinationFloor from Central)
class CommandsHandler implements HttpHandler {
    private final ElevatorController controller;

    public CommandsHandler(ElevatorController controller) {
        this.controller = controller;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        try {
            // Read request JSON: {"pickupFloor": 0, "destinationFloor": 7}
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int pickup = getJsonInt(body, "pickupFloor");
            int destination = getJsonInt(body, "destinationFloor");

            String updatedJson = controller.acceptCommand(pickup, destination);
            StatusHandler.sendResponse(exchange, 201, updatedJson);

        } catch (IllegalArgumentException e) {
            // 400 Bad Request: invalid floors
            StatusHandler.sendResponse(exchange, 400, "{\"error\": \"" + e.getMessage() + "\"}");
        } catch (IllegalStateException e) {
            // 409 Conflict: elevator is full or in maintenance
            StatusHandler.sendResponse(exchange, 409, "{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    // Simple helper to extract an integer value from a JSON string
    public static int getJsonInt(String json, String key) {
        String search = "\"" + key + "\"";
        int keyIndex = json.indexOf(search);
        if (keyIndex == -1) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
        int colonIndex = json.indexOf(":", keyIndex);
        String afterColon = json.substring(colonIndex + 1).trim();

        String number = "";
        for (int i = 0; i < afterColon.length(); i++) {
            char c = afterColon.charAt(i);
            if (Character.isDigit(c) || c == '-') {
                number += c;
            } else if (!number.isEmpty()) {
                break;
            }
        }
        return Integer.parseInt(number);
    }
}