package strategy.fee;

import model.Token;
import model.enums.VehicleType;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class FixedVehicleTypeFeeStrategy implements FeeCalculationStrategy{
    private static final Map<VehicleType, Double> vehicleBasedCharges = new HashMap<>();

    static {
        vehicleBasedCharges.put(VehicleType.TWO_WHEELER, 20.0);
        vehicleBasedCharges.put(VehicleType.THREE_WHEELER, 30.0);
        vehicleBasedCharges.put(VehicleType.FOUR_WHEELER, 50.0);
    }

    @Override
    public double calculateFee(Token token, Date exitTime) {
        Double charge = vehicleBasedCharges.get(token.getVehicle().getVehicleType());
        if (charge == null) {
            throw new IllegalArgumentException("No fixed fee configured for vehicle type: " + token.getVehicle().getVehicleType());
        }
        return charge;
    }
}
