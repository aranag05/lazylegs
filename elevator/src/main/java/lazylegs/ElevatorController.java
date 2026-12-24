package lazylegs;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Controls a single elevator's movement, stops, and state
public class ElevatorController {

    private static class PassengerTrip {
        final int pickupFloor;
        final int destinationFloor;
        boolean pickedUp = false;

        PassengerTrip(int pickupFloor, int destinationFloor) {
            this.pickupFloor = pickupFloor;
            this.destinationFloor = destinationFloor;
        }
    }

    private final Elevator elevator;
    private final int capacity = 8;
    private boolean inMaintenance = false;
    private boolean doorsOpen = false;

    private final List<Integer> nextStops = new ArrayList<>();
    private final List<PassengerTrip> activeTrips = new ArrayList<>();

    public ElevatorController(Elevator elevator) {
        this.elevator = elevator;
    }

    // Adds a floor to the elevator's stop list
    public synchronized void requestFloor(int floor) {
        if (floor < elevator.getMinFloor() || floor > elevator.getMaxFloor()) {
            throw new IllegalArgumentException("Floor out of range: " + floor);
        }
        if (!nextStops.contains(floor) && floor != elevator.getCurrentFloor()) {
            nextStops.add(floor);
        }
        if (!nextStops.isEmpty()) {
            elevator.setDestinationFloor(nextStops.get(0));
        }
    }

    // Returns direction per OpenAPI spec: "UP", "DOWN", or "NONE"
    public synchronized String getDirection() {
        if (nextStops.isEmpty()) {
            return "NONE";
        }
        int target = nextStops.get(0);
        if (elevator.getCurrentFloor() < target) {
            return "UP";
        } else if (elevator.getCurrentFloor() > target) {
            return "DOWN";
        } else {
            return "NONE";
        }
    }

    // Returns state per OpenAPI spec: "IDLE", "MOVING", "DOORS_OPEN", or "MAINTENANCE"
    public synchronized String getState() {
        if (inMaintenance) {
            return "MAINTENANCE";
        }
        if (doorsOpen) {
            return "DOORS_OPEN";
        }
        if (!nextStops.isEmpty() || !elevator.isIdle()) {
            return "MOVING";
        }
        return "IDLE";
    }

    public synchronized int getPassengersCount() {
        return activeTrips.size();
    }

    // Called when Central sends POST /api/commands
    public synchronized String acceptCommand(int pickupFloor, int destinationFloor) {
        if (pickupFloor == destinationFloor
                || pickupFloor < elevator.getMinFloor() || pickupFloor > elevator.getMaxFloor()
                || destinationFloor < elevator.getMinFloor() || destinationFloor > elevator.getMaxFloor()) {
            throw new IllegalArgumentException("Invalid floors");
        }
        if (inMaintenance || activeTrips.size() >= capacity) {
            throw new IllegalStateException("Elevator is full or in maintenance");
        }

        PassengerTrip trip = new PassengerTrip(pickupFloor, destinationFloor);
        if (pickupFloor == elevator.getCurrentFloor()) {
            trip.pickedUp = true;
        } else {
            requestFloor(pickupFloor);
        }
        activeTrips.add(trip);
        requestFloor(destinationFloor);

        return getStatusJson();
    }

    // Builds the CommandResponse JSON string for GET /api/status and POST /api/commands
    public synchronized String getStatusJson() {
        return "{"
                + "\"elevatorId\": \"" + elevator.getId() + "\", "
                + "\"elevatorState\": \"" + getState() + "\", "
                + "\"currentFloor\": " + elevator.getCurrentFloor() + ", "
                + "\"nextStops\": " + nextStops.toString() + ", "
                + "\"passengers\": " + activeTrips.size() + ", "
                + "\"capacity\": " + capacity + ", "
                + "\"direction\": \"" + getDirection() + "\""
                + "}";
    }

    // Moves the elevator one floor toward its next stop and handles boarding/alighting
    public synchronized void move() {
        doorsOpen = false;
        if (elevator.isIdle() && nextStops.isEmpty()) {
            return;
        }
        elevator.moveOneFloor();

        int current = elevator.getCurrentFloor();
        if (!nextStops.isEmpty() && current == nextStops.get(0)) {
            doorsOpen = true;
            nextStops.remove(0);

            // Επιβίβαση / αποβίβαση στον τρέχοντα όροφο
            Iterator<PassengerTrip> it = activeTrips.iterator();
            while (it.hasNext()) {
                PassengerTrip trip = it.next();
                if (!trip.pickedUp && trip.pickupFloor == current) {
                    trip.pickedUp = true;
                } else if (trip.pickedUp && trip.destinationFloor == current) {
                    it.remove(); // Μειώνει αυτόματα το passengers κατά 1
                }
            }

            if (!nextStops.isEmpty()) {
                elevator.setDestinationFloor(nextStops.get(0));
            }
        }
    }

    public Elevator getElevator() {
        return elevator;
    }

    public boolean isIdle() {
        return elevator.isIdle() && nextStops.isEmpty();
    }
}
