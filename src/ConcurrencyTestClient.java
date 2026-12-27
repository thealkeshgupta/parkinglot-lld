import controller.TokenController;
import dto.request.IssueTicketRequestDTO;
import dto.response.IssueTicketResponseDTO;
import model.Floor;
import model.Gate;
import model.Operator;
import model.ParkingSpot;
import model.Token;
import model.enums.FloorStatus;
import model.enums.GateStatus;
import model.enums.GateType;
import model.enums.ParkingSpotStatus;
import model.enums.VehicleType;
import repository.FloorRepository;
import repository.GateRepository;
import repository.ParkingSpotRepository;
import repository.TokenRepository;
import repository.VehicleRepository;
import service.TokenService;
import strategy.spot.NearestSpotStrategy;
import strategy.spot.SpotAssignmentStrategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Initial draft scaffolded with a coding assistant, then reviewed and adapted to this codebase.
 * Standalone concurrency test for TokenService's per-vehicle-type spot locking.
 */
public class ConcurrencyTestClient {
    private static final int SPOTS_PER_TYPE = 10;
    private static final int REQUESTS_PER_TYPE = 30;
    private static final int THREADS = 30;

    public static void main(String[] args) throws Exception {
        runStressTest();
        runCrossTypeNonBlockingDemo();
    }

    private static void runStressTest() throws Exception {
        GateRepository gateRepository = new GateRepository();
        VehicleRepository vehicleRepository = new VehicleRepository();
        ParkingSpotRepository spotRepository = new ParkingSpotRepository();
        TokenRepository tokenRepository = new TokenRepository();

        Gate gate = gateRepository.save(new Gate(
                "1",
                GateType.ENTRY,
                new Operator("Alice", "alice@email.com", new Date(), new Date()),
                GateStatus.OPEN
        ));

        Floor floor = new Floor("Ground", List.of(), FloorStatus.OPEN);
        List<ParkingSpot> spots = new ArrayList<>();
        for (VehicleType type : VehicleType.values()) {
            for (int i = 1; i <= SPOTS_PER_TYPE; i++) {
                spots.add(new ParkingSpot(
                        type.name().charAt(0) + String.format("%02d", i),
                        type,
                        ParkingSpotStatus.EMPTY,
                        floor
                ));
            }
        }
        floor.setParkingSpots(spots);
        spots.forEach(spotRepository::save);
        new FloorRepository().save(floor);

        TokenService tokenService = new TokenService(
                gateRepository, spotRepository, new NearestSpotStrategy(),
                vehicleRepository, tokenRepository
        );
        TokenController controller = new TokenController(tokenService);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Map.Entry<VehicleType, Future<IssueTicketResponseDTO>>> futures = new ArrayList<>();

        for (VehicleType type : VehicleType.values()) {
            for (int i = 1; i <= REQUESTS_PER_TYPE; i++) {
                final int requestNo = i;
                Future<IssueTicketResponseDTO> future = pool.submit(() -> {
                    startLatch.await();
                    return controller.issueToken(new IssueTicketRequestDTO(
                            "Owner-" + type + "-" + requestNo,
                            "VH-" + type + "-" + requestNo,
                            type,
                            gate.getGateName()
                    ));
                });
                futures.add(Map.entry(type, future));
            }
        }

        long startMs = System.currentTimeMillis();
        startLatch.countDown();

        Map<VehicleType, Integer> issuedPerType = new EnumMap<>(VehicleType.class);
        int exhaustedCount = 0;
        for (Map.Entry<VehicleType, Future<IssueTicketResponseDTO>> entry : futures) {
            try {
                IssueTicketResponseDTO response = entry.getValue().get();
                if (response.getTokenNumber() == null || response.getSpotNumber() == null) {
                    throw new AssertionError("Incomplete response: " + response);
                }
                issuedPerType.merge(entry.getKey(), 1, Integer::sum);
            } catch (Exception e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                if (cause instanceof NoSuchElementException) {
                    exhaustedCount++;
                } else {
                    throw new AssertionError("Unexpected failure for " + entry.getKey(), cause);
                }
            }
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        List<Token> tokens = tokenRepository.findAll();
        Set<ParkingSpot> assignedSpots = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Token token : tokens) {
            if (!assignedSpots.add(token.getAssignedSpot())) {
                throw new AssertionError("Duplicate ParkingSpot assigned: " + token.getAssignedSpot().getSpotNumber());
            }
            if (token.getAssignedSpot().getParkingSpotStatus() != ParkingSpotStatus.OCCUPIED) {
                throw new AssertionError("Assigned spot is not OCCUPIED: " + token.getAssignedSpot().getSpotNumber());
            }
        }

        int expectedExhausted = VehicleType.values().length * (REQUESTS_PER_TYPE - SPOTS_PER_TYPE);
        if (tokens.size() != VehicleType.values().length * SPOTS_PER_TYPE || exhaustedCount != expectedExhausted) {
            throw new AssertionError("Unexpected counts: tokens=" + tokens.size()
                    + ", exhausted=" + exhaustedCount + ", expectedExhausted=" + expectedExhausted);
        }
        for (VehicleType type : VehicleType.values()) {
            if (!Integer.valueOf(SPOTS_PER_TYPE).equals(issuedPerType.get(type))) {
                throw new AssertionError("Wrong issue count for " + type + ": " + issuedPerType.get(type));
            }
        }

        System.out.printf("Stress test PASSED in %d ms: %d tokens (no duplicate spots), %d NoSuchElementException, issues per type = %s%n",
                System.currentTimeMillis() - startMs, tokens.size(), exhaustedCount, issuedPerType);
    }

    /**
     * Uses a deliberately slow strategy to show that each vehicle type holds its own lock:
     * 3 concurrent requests across 3 types finish in ~1x delay instead of ~3x.
     */
    private static void runCrossTypeNonBlockingDemo() throws Exception {
        final long delayMs = 150;
        SpotAssignmentStrategy slowStrategy = (spots, vehicleType) -> {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new NearestSpotStrategy().assignSpot(spots, vehicleType);
        };

        GateRepository gateRepository = new GateRepository();
        VehicleRepository vehicleRepository = new VehicleRepository();
        ParkingSpotRepository spotRepository = new ParkingSpotRepository();
        TokenRepository tokenRepository = new TokenRepository();

        Gate gate = gateRepository.save(new Gate(
                "1", GateType.ENTRY,
                new Operator("Alice", "alice@email.com", new Date(), new Date()),
                GateStatus.OPEN
        ));
        Floor floor = new Floor("Ground", List.of(), FloorStatus.OPEN);
        ParkingSpot spot = new ParkingSpot("A1", VehicleType.TWO_WHEELER, ParkingSpotStatus.EMPTY, floor);
        floor.setParkingSpots(List.of(spot));
        spotRepository.save(spot);
        new FloorRepository().save(floor);

        TokenService service = new TokenService(
                gateRepository, spotRepository, slowStrategy,
                vehicleRepository, tokenRepository
        );
        TokenController controller = new TokenController(service);

        ExecutorService pool = Executors.newFixedThreadPool(VehicleType.values().length);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<IssueTicketResponseDTO>> futures = new ArrayList<>();
        int requestNo = 0;
        for (VehicleType type : VehicleType.values()) {
            final int n = ++requestNo;
            futures.add(pool.submit(() -> {
                startLatch.await();
                return controller.issueToken(new IssueTicketRequestDTO(
                        "Owner-" + n, "VH-" + n, type, gate.getGateName()
                ));
            }));
        }

        long startMs = System.currentTimeMillis();
        startLatch.countDown();
        int successes = 0;
        for (Future<IssueTicketResponseDTO> future : futures) {
            try {
                future.get();
                successes++;
            } catch (Exception e) {
                Throwable cause = e.getCause() == null ? e : e.getCause();
                if (!(cause instanceof NoSuchElementException)) {
                    throw new AssertionError("Unexpected failure", cause);
                }
            }
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        long elapsedMs = System.currentTimeMillis() - startMs;
        if (elapsedMs >= VehicleType.values().length * delayMs) {
            throw new AssertionError("Different vehicle types appear to be serialized: " + elapsedMs + " ms");
        }
        System.out.printf("Non-blocking demo PASSED in %d ms (~%d ms per type if serialized): %d successful tokens%n",
                elapsedMs, delayMs, successes);
    }
}
