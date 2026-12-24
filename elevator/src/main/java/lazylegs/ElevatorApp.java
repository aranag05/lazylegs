package lazylegs;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class ElevatorApp {

    public static void main(String[] args) throws IOException {
        // Εκτέλεση: java lazylegs.ElevatorApp <ID> [minFloor] [maxFloor] [msPerFloor]
        // Παράδειγμα: java lazylegs.ElevatorApp A 0 29 1000
        char id = args.length > 0 ? args[0].toUpperCase().charAt(0) : 'A';
        int minFloor = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        int maxFloor = args.length > 2 ? Integer.parseInt(args[2]) : 29;
        int msPerFloor = args.length > 3 ? Integer.parseInt(args[3]) : 1000;

        // OpenAPI spec: A = 8001, B = 8002, C = 8003, ...
        int port = 8001 + (id - 'A');

        Elevator elevator = new Elevator(id, minFloor, minFloor, maxFloor);
        ElevatorController controller = new ElevatorController(elevator);

        // Background simulation thread
        Thread simThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(msPerFloor);
                    if (!controller.isIdle()) {
                        controller.move();
                        System.out.println("[Elevator " + id + "] " + controller.getStatusJson());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        simThread.setDaemon(true);
        simThread.start();

        // REST Server
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/status", exchange -> {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJson(exchange, 200, controller.getStatusJson());
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
        });

        server.createContext("/api/commands", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                try {
                    int pickup = extractInt(body, "pickupFloor");
                    int destination = extractInt(body, "destinationFloor");
                    String responseJson = controller.acceptCommand(pickup, destination);
                    // OpenAPI spec: 201 Created
                    sendJson(exchange, 201, responseJson);
                } catch (IllegalArgumentException e) {
                    sendJson(exchange, 400, "{\"error\":\"" + e.getMessage() + "\"}");
                } catch (IllegalStateException e) {
                    sendJson(exchange, 409, "{\"error\":\"" + e.getMessage() + "\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
        });

        server.start();
        System.out.printf("[Elevator %c] Listening on http://localhost:%d (floors %d-%d, %dms/floor)%n",
                id, port, minFloor, maxFloor, msPerFloor);
    }

    private static int extractInt(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        throw new IllegalArgumentException("Missing or invalid field: " + key);
    }

    private static void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
