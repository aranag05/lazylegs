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

    // volatile γιατί τα διαβάζει το simThread και τα αλλάζει το HTTP thread (PUT /api/params)
    private static volatile int msPerFloor = 1000;
    private static volatile int doorTimeMs = 2000;

    public static void main(String[] args) throws IOException {
        // Προεπιλεγμένες τιμές
        char id = 'A';
        int minFloor = 0;
        int maxFloor = 29;
        int capacity = 8;

        // Υποστήριξη ΚΑΙ για flags (--id=A --floors=30 --msPerFloor=500 --doorTimeMs=1500 --capacity=8)
        // ΚΑΙ για positional args (java lazylegs.ElevatorApp A 0 29 1000)
        boolean usesFlags = args.length > 0 && args[0].startsWith("--");
        if (usesFlags) {
            for (String arg : args) {
                if (arg.startsWith("--id=")) {
                    id = arg.substring(5).toUpperCase().charAt(0);
                } else if (arg.startsWith("--minFloor=")) {
                    minFloor = Integer.parseInt(arg.substring(11));
                } else if (arg.startsWith("--maxFloor=")) {
                    maxFloor = Integer.parseInt(arg.substring(11));
                } else if (arg.startsWith("--floors=")) {
                    int floors = Integer.parseInt(arg.substring(9));
                    maxFloor = minFloor + floors - 1;
                } else if (arg.startsWith("--msPerFloor=")) {
                    msPerFloor = Integer.parseInt(arg.substring(13));
                } else if (arg.startsWith("--doorTimeMs=")) {
                    doorTimeMs = Integer.parseInt(arg.substring(13));
                } else if (arg.startsWith("--capacity=")) {
                    capacity = Integer.parseInt(arg.substring(11));
                }
            }
        } else {
            id = args.length > 0 ? args[0].toUpperCase().charAt(0) : 'A';
            minFloor = args.length > 1 ? Integer.parseInt(args[1]) : 0;
            maxFloor = args.length > 2 ? Integer.parseInt(args[2]) : 29;
            msPerFloor = args.length > 3 ? Integer.parseInt(args[3]) : 1000;
        }

        // OpenAPI spec: A = 8001, B = 8002, C = 8003, ...
        int port = 8001 + (id - 'A');
        final char elevatorId = id;

        Elevator elevator = new Elevator(elevatorId, minFloor, minFloor, maxFloor);
        ElevatorController controller = new ElevatorController(elevator);
        controller.setCapacity(capacity);

        // Background simulation thread με ξεχωριστό χρόνο για κίνηση και πόρτες
        Thread simThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    int sleepMs = controller.isDoorsOpen() ? doorTimeMs : msPerFloor;
                    Thread.sleep(Math.max(10, sleepMs));

                    if (!controller.isIdle() || controller.isDoorsOpen()) {
                        controller.move();
                        System.out.println("[Elevator " + elevatorId + "] " + controller.getStatusJson());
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

        // Νέο endpoint: PUT /api/params για δυναμική ρύθμιση από το evaluation
        server.createContext("/api/params", exchange -> {
            if ("PUT".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                try {
                    Integer newMsPerFloor = extractOptionalInt(body, "msPerFloor");
                    Integer newDoorTimeMs = extractOptionalInt(body, "doorTimeMs");
                    Integer newCapacity = extractOptionalInt(body, "capacity");

                    if (newMsPerFloor != null && newMsPerFloor > 0) {
                        msPerFloor = newMsPerFloor;
                    }
                    if (newDoorTimeMs != null && newDoorTimeMs >= 0) {
                        doorTimeMs = newDoorTimeMs;
                    }
                    if (newCapacity != null && newCapacity > 0) {
                        controller.setCapacity(newCapacity);
                    }

                    String response = String.format(
                            "{\"msPerFloor\":%d,\"doorTimeMs\":%d,\"capacity\":%d}",
                            msPerFloor, doorTimeMs, controller.getCapacity()
                    );
                    sendJson(exchange, 200, response);
                } catch (IllegalArgumentException e) {
                    sendJson(exchange, 400, "{\"error\":\"" + e.getMessage() + "\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
        });

        server.start();
        System.out.printf(
                "[Elevator %c] Listening on http://localhost:%d (floors %d-%d, %dms/floor, %dms doors, capacity %d)%n",
                elevatorId, port, minFloor, maxFloor, msPerFloor, doorTimeMs, capacity
        );
    }

    private static int extractInt(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        throw new IllegalArgumentException("Missing or invalid field: " + key);
    }

    private static Integer extractOptionalInt(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return null;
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
