package strategy.spot;

import model.ParkingSpot;
import model.enums.FloorStatus;
import model.enums.ParkingSpotStatus;
import model.enums.VehicleType;

import java.util.List;
import java.util.Optional;

public class NearestSpotStrategy implements SpotAssignmentStrategy {
    @Override
    public Optional<ParkingSpot> assignSpot(List<ParkingSpot> spots, VehicleType vehicleType) {
        return spots.stream()
                .filter(spot ->
                    spot.getFloor().getFloorStatus().equals(FloorStatus.OPEN) &&
                    spot.getVehicleType().equals(vehicleType) &&
                    spot.getParkingSpotStatus().equals(ParkingSpotStatus.EMPTY))
                .findFirst();
    }
}
