package lazylegs;

import java.io.IOException;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

// Main class: starts either the Central server (port 8080) or an Elevator server (port 8001+)
public class App {
    public static void main(String[] args) throws IOException {
        // Default mode is "central" if no arguments are passed
        String mode = (args.length > 0) ? args[0].toLowerCase() : "central";

        if ("elevator".equals(mode)) {
            char id = (args.length > 1) ? args[1].toUpperCase().charAt(0) : 'A';
            int minFloor = (args.length > 2) ? Integer.parseInt(args[2]) : 0;
            int maxFloor = (args.length > 3) ? Integer.parseInt(args[3]) : 10;
            int port = 8001 + (id - 'A');

            Elevator elevator = new Elevator(id, minFloor, minFloor, maxFloor);
            ElevatorController controller = new ElevatorController(elevator);

            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/api/status", new StatusHandler(controller));
            server.createContext("/api/commands", new CommandsHandler(controller));
            server.setExecutor(null);
            server.start();

            System.out.println("Elevator " + id + " started on port " + port);
        } else {
            int numElevators = (args.length > 1) ? Integer.parseInt(args[1]) : 4;
            int minFloor = (args.length > 2) ? Integer.parseInt(args[2]) : 0;
            int maxFloor = (args.length > 3) ? Integer.parseInt(args[3]) : 10;

            CentralControl central = new CentralControl(numElevators, minFloor, maxFloor);

            HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
            server.createContext("/api/calls", new CallsHandler(central));
            server.createContext("/api/elevators", new ElevatorsHandler(central));
            server.setExecutor(null);
            server.start();

            System.out.println("Central server started on port 8080");
        }
    }
}