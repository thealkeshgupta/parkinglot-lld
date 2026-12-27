package strategy.spot;

import model.ParkingSpot;
import model.enums.VehicleType;

import java.util.List;
import java.util.Optional;

public interface SpotAssignmentStrategy {
    Optional<ParkingSpot> assignSpot(List<ParkingSpot> spots, VehicleType vehicleType);
}
