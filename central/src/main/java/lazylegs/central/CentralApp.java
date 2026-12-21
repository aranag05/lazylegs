package lazylegs.central;

import io.javalin.Javalin;
import java.util.Locale;
import lazylegs.common.Args;
import lazylegs.common.BuildingConfig;
import lazylegs.common.CallRequest;
import lazylegs.common.DispatchStrategy;
import lazylegs.common.ElevatorIds;
import lazylegs.common.OperationParams;
import lazylegs.common.RestClient;
import lazylegs.common.Web;

/*
Central control system, on port 8080

Run: java -jar central/target/central.jar --floors 30 --elevators 4
     [--strategy GROUP_BY_DESTINATION|NEAREST_CAR] [--elevator-host localhost] [--port 8080]

With --floors 30 the floors are 0 (ground floor) to 29. With --elevators 4 the elevators are
A-D, on ports 8001-8004 of --elevator-host
*/
public final class CentralApp {

    /* Port of the central system, as in the common interfaces */
    public static final int PORT = 8080;

    private CentralApp() {
    }

    /* Entry point */
    public static void main(String[] argv) {
        Args args = new Args(argv);
        BuildingConfig config = building(args.getInt("floors", 30), args.getInt("elevators", 4));
        int port = args.getInt("port", PORT);
        String elevatorHost = args.get("elevator-host", "localhost");
        DispatchStrategy strategy = strategy(args.get("strategy", "GROUP_BY_DESTINATION"));

        CentralControl central = new CentralControl(config, new OperationParams(strategy, null),
                elevatorHost, new RestClient());

        start(central, port);
        System.out.println("[central] Floors 0-" + config.highestFloor() + ", elevators "
                + config.elevators() + " at " + ElevatorIds.url(elevatorHost, "A") + "..., listening on "
                + "http://localhost:" + port);
    }

    /*
    Starts the REST server of the central system (docs/openapi.yaml): POST /api/calls and
    GET /api/elevators of the common interfaces, and GET/PUT /api/config (LazyLegs extension
    for the evaluation)
    */
    public static Javalin start(CentralControl central, int port) {
        Javalin app = Web.server();
        app.exception(CentralControl.FloorOutOfRangeException.class, (e, ctx) ->
                Web.json(ctx, 400, e.error()));

        app.post("/api/calls", ctx ->
                Web.json(ctx, 201, central.handleCall(Web.body(ctx, CallRequest.class))));
        app.get("/api/elevators", ctx -> Web.json(ctx, 200, central.elevators()));

        app.get("/api/config", ctx -> Web.json(ctx, 200, central.config()));
        app.put("/api/config", ctx ->
                Web.json(ctx, 200, central.updateParams(Web.body(ctx, OperationParams.class))));
        return app.start(port);
    }

    /* The building from the arguments: floors (3-200, from 0) and elevators (2-20) */
    static BuildingConfig building(int floors, int elevators) {
        if (floors < 3 || floors > 200) {
            throw new IllegalArgumentException("--floors must be 3-200, got: " + floors);
        }
        return new BuildingConfig(0, floors - 1, ElevatorIds.first(elevators));
    }

    /* Reads the value of --strategy (NEAREST_CAR or GROUP_BY_DESTINATION) */
    static DispatchStrategy strategy(String value) {
        try {
            return DispatchStrategy.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("--strategy must be NEAREST_CAR or "
                    + "GROUP_BY_DESTINATION, got: " + value, e);
        }
    }
}
