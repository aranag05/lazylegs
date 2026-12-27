package lazylegs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

// Controls a single elevator's movement, stops, and state using LOOK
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
    private int capacity = 8;
    private boolean inMaintenance = false;
    private boolean doorsOpen = false;
    private String currentDirection = "NONE"; // "UP", "DOWN", or "NONE"

    private final List<PassengerTrip> activeTrips = new ArrayList<>();

    public ElevatorController(Elevator elevator) {
        this.elevator = elevator;
    }

    // Returns the sorted set of currently active stops derived from activeTrips
    private Set<Integer> getPendingStopsSet() {
        Set<Integer> stops = new TreeSet<>();
        for (PassengerTrip trip : activeTrips) {
            stops.add(trip.pickedUp ? trip.destinationFloor : trip.pickupFloor);
        }
        return stops;
    }

    // Returns the next stops ordered according to the LOOK algorithm
    private List<Integer> getOrderedNextStops() {
        Set<Integer> stops = getPendingStopsSet();
        if (stops.isEmpty()) {
            return Collections.emptyList();
        }

        int current = elevator.getCurrentFloor();
        List<Integer> above = new ArrayList<>();
        List<Integer> below = new ArrayList<>();

        for (int floor : stops) {
            if (floor > current) {
                above.add(floor);
            } else if (floor < current) {
                below.add(floor);
            }
        }
        // Για το LOOK, οι όροφοι προς τα κάτω εξυπηρετούνται από τον μεγαλύτερο προς τον μικρότερο
        Collections.reverse(below);

        List<Integer> ordered = new ArrayList<>();
        if ("DOWN".equals(currentDirection) && !below.isEmpty()) {
            ordered.addAll(below);
            ordered.addAll(above);
        } else if (!above.isEmpty()) {
            ordered.addAll(above);
            ordered.addAll(below);
        } else {
            ordered.addAll(below);
        }
        return ordered;
    }

    // Updates currentDirection and elevator destination using LOOK
    private void updateDirectionAndTarget() {
        List<Integer> ordered = getOrderedNextStops();
        if (ordered.isEmpty()) {
            currentDirection = "NONE";
            elevator.setDestinationFloor(elevator.getCurrentFloor());
            return;
        }

        int current = elevator.getCurrentFloor();
        int nextTarget = ordered.get(0);
        if (nextTarget > current) {
            currentDirection = "UP";
        } else if (nextTarget < current) {
            currentDirection = "DOWN";
        }
        elevator.setDestinationFloor(nextTarget);
    }

    // Adds a floor request (kept for compatibility if called directly)
    public synchronized void requestFloor(int floor) {
        if (floor < elevator.getMinFloor() || floor > elevator.getMaxFloor()) {
            throw new IllegalArgumentException("Floor out of range: " + floor);
        }
        if (floor == elevator.getCurrentFloor()) {
            return;
        }
        PassengerTrip dummy = new PassengerTrip(elevator.getCurrentFloor(), floor);
        dummy.pickedUp = true;
        activeTrips.add(dummy);
        updateDirectionAndTarget();
    }

    // Returns direction per OpenAPI spec: "UP", "DOWN", or "NONE"
    public synchronized String getDirection() {
        if (activeTrips.isEmpty()) {
            return "NONE";
        }
        return currentDirection;
    }

    // Returns state per OpenAPI spec: "IDLE", "MOVING", "DOORS_OPEN", or "MAINTENANCE"
    public synchronized String getState() {
        if (inMaintenance) {
            return "MAINTENANCE";
        }
        if (doorsOpen) {
            return "DOORS_OPEN";
        }
        if (!activeTrips.isEmpty() || !elevator.isIdle()) {
            return "MOVING";
        }
        return "IDLE";
    }

    public synchronized int getPassengersCount() {
        return activeTrips.size();
    }

    public synchronized boolean isDoorsOpen() {
        return doorsOpen;
    }

    public synchronized int getCapacity() {
        return capacity;
    }

    public synchronized void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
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
            doorsOpen = true;
        }
        activeTrips.add(trip);
        updateDirectionAndTarget();

        return getStatusJson();
    }

    // Builds the CommandResponse JSON string for GET /api/status and POST /api/commands
    public synchronized String getStatusJson() {
        return "{"
                + "\"elevatorId\": \"" + elevator.getId() + "\", "
                + "\"elevatorState\": \"" + getState() + "\", "
                + "\"currentFloor\": " + elevator.getCurrentFloor() + ", "
                + "\"nextStops\": " + getOrderedNextStops().toString() + ", "
                + "\"passengers\": " + activeTrips.size() + ", "
                + "\"capacity\": " + capacity + ", "
                + "\"direction\": \"" + getDirection() + "\""
                + "}";
    }

    // Moves the elevator one floor toward its next stop and handles boarding/alighting
    public synchronized void move() {
        if (doorsOpen) {
            doorsOpen = false;
            updateDirectionAndTarget();
            return;
        }

        if (activeTrips.isEmpty()) {
            currentDirection = "NONE";
            return;
        }

        updateDirectionAndTarget();
        elevator.moveOneFloor();

        int current = elevator.getCurrentFloor();
        boolean stoppedHere = false;

        // 1. Πρώτα αποβίβαση όσων έχουν φτάσει στον προορισμό τους
        Iterator<PassengerTrip> it = activeTrips.iterator();
        while (it.hasNext()) {
            PassengerTrip trip = it.next();
            if (trip.pickedUp && trip.destinationFloor == current) {
                it.remove();
                stoppedHere = true;
            }
        }

        // 2. Μετά επιβίβαση όσων περιμένουν σε αυτόν τον όροφο
        for (PassengerTrip trip : activeTrips) {
            if (!trip.pickedUp && trip.pickupFloor == current) {
                trip.pickedUp = true;
                stoppedHere = true;
            }
        }

        if (stoppedHere) {
            doorsOpen = true;
        }

        updateDirectionAndTarget();
    }

    public Elevator getElevator() {
        return elevator;
    }

    public synchronized boolean isIdle() {
        return activeTrips.isEmpty() && !doorsOpen && elevator.isIdle();
    }
}
