package model;

import model.enums.ParkingLotStatus;
import model.enums.VehicleType;
import strategy.fee.FeeCalculationStrategy;
import strategy.slot.SlotAssignmentStrategy;

import java.util.List;

public class ParkingLot extends BaseEntity {
    private List<Floor> floors;
    private List<Gate> gates;
    private ParkingLotStatus parkingLotStatus;
    private List<VehicleType> allowedVehicleTypes;
    private FeeCalculationStrategy feeCalculationStrategy;
    private SlotAssignmentStrategy slotAssignmentStrategy;
}
