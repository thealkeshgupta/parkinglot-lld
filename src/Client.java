import controller.BillController;
import controller.TokenController;
import dto.request.IssueBillRequestDTO;
import dto.request.IssueTicketRequestDTO;
import dto.response.IssueBillResponseDTO;
import dto.response.IssueTicketResponseDTO;
import model.Floor;
import model.Gate;
import model.Operator;
import model.ParkingSpot;
import model.enums.*;
import repository.*;
import service.BillService;
import service.TokenService;
import strategy.fee.FeeCalculationStrategy;
import strategy.fee.HourlyVehicleTypeFeeStrategy;
import strategy.spot.NearestSpotStrategy;
import strategy.spot.SpotAssignmentStrategy;

import java.util.Date;
import java.util.List;

public class Client {
    public static void main(String[] args) {
        GateRepository gateRepository = new GateRepository();
        VehicleRepository vehicleRepository = new VehicleRepository();
        ParkingSpotRepository parkingSpotRepository = new ParkingSpotRepository();
        TokenRepository tokenRepository = new TokenRepository();
        FloorRepository floorRepository = new FloorRepository();
        BillRepository billRepository = new BillRepository();

        SpotAssignmentStrategy spotAssignmentStrategy = new NearestSpotStrategy();
        FeeCalculationStrategy feeCalculationStrategy = new HourlyVehicleTypeFeeStrategy();

        TokenService tokenService = new TokenService(
                gateRepository,
                parkingSpotRepository,
                spotAssignmentStrategy,
                vehicleRepository,
                tokenRepository
        );

        BillService billService = new BillService(
                gateRepository,
                tokenRepository,
                billRepository,
                parkingSpotRepository,
                feeCalculationStrategy
        );

        TokenController tokenController = new TokenController(tokenService);
        BillController billController = new BillController(billService);

        // Created an entry gate
        Gate entryGate = new Gate(
                "1",
                GateType.ENTRY,
                new Operator(
                        "Alice",
                        "alice@email.com",
                        new Date(),
                        new Date()
                ),
                GateStatus.OPEN
        );

        // Created an exit gate
        Gate exitGate = new Gate(
                "2",
                GateType.EXIT,
                new Operator(
                        "John",
                        "john@email.com",
                        new Date(),
                        new Date()
                ),
                GateStatus.OPEN
        );

        // Created a floor
        Floor floor = new Floor("Ground", List.of(), FloorStatus.OPEN);

        // Created few parking spots
        ParkingSpot spot1 = new ParkingSpot("A1", VehicleType.FOUR_WHEELER, ParkingSpotStatus.EMPTY, floor);
        ParkingSpot spot2 = new ParkingSpot("A2", VehicleType.FOUR_WHEELER, ParkingSpotStatus.EMPTY, floor);

        ParkingSpot spot3 = new ParkingSpot("B1", VehicleType.TWO_WHEELER, ParkingSpotStatus.EMPTY, floor);
        ParkingSpot spot4 = new ParkingSpot("B2", VehicleType.TWO_WHEELER, ParkingSpotStatus.EMPTY, floor);

        ParkingSpot spot5 = new ParkingSpot("C1", VehicleType.THREE_WHEELER, ParkingSpotStatus.EMPTY, floor);

        // Added spots to the floor
        floor.setParkingSpots(List.of(spot1, spot2, spot3, spot4, spot5));

        parkingSpotRepository.save(spot1);
        parkingSpotRepository.save(spot2);
        parkingSpotRepository.save(spot3);
        parkingSpotRepository.save(spot4);
        parkingSpotRepository.save(spot5);

        floorRepository.save(floor);

        entryGate = gateRepository.save(entryGate);
        exitGate = gateRepository.save(exitGate);

        IssueTicketRequestDTO request1 = new IssueTicketRequestDTO(
                "Bob",
                "ABC12DE3456",
                VehicleType.FOUR_WHEELER,
                String.valueOf(entryGate.getId())
        );

        IssueTicketRequestDTO request2 = new IssueTicketRequestDTO(
                "Clark",
                "ABC12DE7890",
                VehicleType.FOUR_WHEELER,
                String.valueOf(entryGate.getId())
        );

        IssueTicketResponseDTO response1 = tokenController.issueToken(request1);
        IssueTicketResponseDTO response2 = tokenController.issueToken(request2);
        System.out.println("Ticket Generated: " + response1);
        System.out.println("Ticket Generated: " + response2);

        IssueBillRequestDTO billRequest1 = new IssueBillRequestDTO(
                response1.getTokenNumber(),
                String.valueOf(exitGate.getId())
        );

        IssueBillResponseDTO billResponse1 = billController.generateBill(billRequest1);
        System.out.println("Bill Generated: " + billResponse1);

        // Spot should be free after bill generation (Option 1)
        System.out.println("Spot A1 status after billing: " + spot1.getParkingSpotStatus());
    }
}
