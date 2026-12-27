package service;

import dto.request.IssueTicketRequestDTO;
import model.Gate;
import model.ParkingSpot;
import model.Token;
import model.Vehicle;
import model.enums.GateStatus;
import model.enums.GateType;
import model.enums.ParkingSpotStatus;
import repository.GateRepository;
import repository.ParkingSpotRepository;
import repository.TokenRepository;
import repository.VehicleRepository;
import strategy.spot.SpotAssignmentStrategy;

import java.util.Date;
import java.util.NoSuchElementException;
import java.util.UUID;

public class TokenService {
    private final GateRepository gateRepository;
    private final ParkingSpotRepository spotRepository;
    private final SpotAssignmentStrategy spotAssignmentStrategy;
    private final VehicleRepository vehicleRepository;
    private final TokenRepository tokenRepository;

    public TokenService(GateRepository gateRepository, ParkingSpotRepository spotRepository, SpotAssignmentStrategy spotAssignmentStrategy, VehicleRepository vehicleRepository, TokenRepository tokenRepository) {
        this.gateRepository = gateRepository;
        this.spotRepository = spotRepository;
        this.spotAssignmentStrategy = spotAssignmentStrategy;
        this.vehicleRepository = vehicleRepository;
        this.tokenRepository = tokenRepository;
    }

    public Token issueToken(IssueTicketRequestDTO request) {
        validate(request);

        Gate gate = gateRepository.findById(Integer.parseInt(request.getGateName()))
                .orElseThrow(() -> new IllegalArgumentException("Entry Gate Doesn't Exist: " + request.getGateName()));

        if(gate.getGateType() != GateType.ENTRY){
            throw new IllegalArgumentException("Gate " + gate.getGateName() + " isn't an entry gate");
        }

        if(gate.getGateStatus() != GateStatus.OPEN){
            throw new IllegalArgumentException("Gate " + gate.getGateName() + " is " + gate.getGateStatus());
        }

        ParkingSpot spot = spotAssignmentStrategy.assignSpot(
                spotRepository.findAll(),
                request.getVehicleType()
        ).orElseThrow(() -> new NoSuchElementException("No Spots Found for " + request.getVehicleType()));

        spot.setParkingSpotStatus(ParkingSpotStatus.OCCUPIED);
        spotRepository.save(spot);

        Vehicle vehicle = vehicleRepository.save(new Vehicle(
                request.getOwnerName(),
                request.getVehicleNumber(),
                request.getVehicleType()
        ));

        Token token = new Token(
                String.valueOf(UUID.randomUUID()),
                new Date(),
                vehicle,
                spot,
                spot.getFloor(),
                gate,
                gate.getOperator()
        );

        return tokenRepository.save(token);
    }

    private void validate(IssueTicketRequestDTO request){
        if(request == null) {
            throw new IllegalArgumentException("Request is missing");
        }

        if(request.getVehicleNumber() == null || request.getVehicleNumber().isBlank()) {
            throw new IllegalArgumentException("Vehicle number is required");
        }

        if(request.getVehicleType() == null) {
            throw new IllegalArgumentException("Vehicle type is required");
        }

        if (request.getGateName() == null || request.getGateName().isBlank()) {
            throw new IllegalArgumentException("Gate name is required");
        }
    }
}
