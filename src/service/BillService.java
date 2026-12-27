package service;

import dto.request.IssueBillRequestDTO;
import model.Bill;
import model.Gate;
import model.ParkingSpot;
import model.Token;
import model.enums.BillStatus;
import model.enums.GateStatus;
import model.enums.GateType;
import model.enums.ParkingSpotStatus;
import repository.BillRepository;
import repository.GateRepository;
import repository.ParkingSpotRepository;
import repository.TokenRepository;
import strategy.fee.FeeCalculationStrategy;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class BillService {

    private final GateRepository gateRepository;
    private final TokenRepository tokenRepository;
    private final BillRepository billRepository;
    private final ParkingSpotRepository spotRepository;
    private final FeeCalculationStrategy feeCalculationStrategy;

    public BillService(GateRepository gateRepository, TokenRepository tokenRepository, BillRepository billRepository, ParkingSpotRepository spotRepository, FeeCalculationStrategy feeCalculationStrategy) {
        this.gateRepository = gateRepository;
        this.tokenRepository = tokenRepository;
        this.billRepository = billRepository;
        this.spotRepository = spotRepository;
        this.feeCalculationStrategy = feeCalculationStrategy;
    }

    private final ConcurrentMap<String, Object> billLocksByToken = new ConcurrentHashMap<>();

    public Bill generateBill(IssueBillRequestDTO request) {
        validate(request);

        Gate gate = gateRepository.findById(Integer.parseInt(request.getGateName()))
                .orElseThrow(() -> new IllegalArgumentException("Exit Gate Doesn't Exist: " + request.getGateName()));

        if(gate.getGateType() != GateType.EXIT){
            throw new IllegalArgumentException("Gate " + gate.getGateName() + " isn't an exit gate");
        }

        if(gate.getGateStatus() != GateStatus.OPEN){
            throw new IllegalArgumentException("Gate " + gate.getGateName() + " is " + gate.getGateStatus());
        }

        Token token = tokenRepository.findByTokenNumber(request.getTokenNumber())
                .orElseThrow(() -> new IllegalArgumentException("Token Doesn't Exist: " + request.getTokenNumber()));

        String tokenNumber = token.getTokenNumber();
        Object lock = billLocksByToken.computeIfAbsent(tokenNumber, k -> new Object());

        synchronized (lock){
            Optional<Bill> alreadyExistingBill = billRepository.findByTokenId(token.getId());

            if(alreadyExistingBill.isPresent()){
                throw new IllegalStateException("Bill already generated for token: " + tokenNumber);
            }

            Date exitTime = new Date();

            double amount = feeCalculationStrategy.calculateFee(token, exitTime);

            Bill bill = new Bill(UUID.randomUUID().toString() ,token, exitTime, amount, gate, gate.getOperator(), BillStatus.GENERATED, new ArrayList<>());

            ParkingSpot spot = token.getAssignedSpot();
            spot.setParkingSpotStatus(ParkingSpotStatus.EMPTY);
            spotRepository.save(spot);

            return billRepository.save(bill);
        }
    }

    private void validate(IssueBillRequestDTO request){
        if(request == null) {
            throw new IllegalArgumentException("Request is missing");
        }

        if(request.getTokenNumber() == null || request.getTokenNumber().isBlank()) {
            throw new IllegalArgumentException("Token number is required");
        }

        if(request.getGateName() == null || request.getGateName().isBlank()) {
            throw new IllegalArgumentException("Exit gate name is required");
        }
    }

}
