package lazylegs;

public class PassengerRequest {
    private final int sourceFloor;
    private final int destinationFloor;

    public PassengerRequest(int sourceFloor, int destinationFloor) {
        if (sourceFloor == destinationFloor) {
            throw new IllegalArgumentException(
                "Source floor and destination floor cannot be the same: " + sourceFloor
            );
        }
        this.sourceFloor = sourceFloor;
        this.destinationFloor = destinationFloor;
    }

    public int getSourceFloor() {
        return sourceFloor;
    }

    public int getDestinationFloor() {
        return destinationFloor;
    }

    public boolean isGoingUp() {
        return destinationFloor > sourceFloor;
    }
}

