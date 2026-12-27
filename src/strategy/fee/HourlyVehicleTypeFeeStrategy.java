package strategy.fee;

import model.Token;
import model.enums.VehicleType;

import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class HourlyVehicleTypeFeeStrategy implements FeeCalculationStrategy{
    private static final double BASE_FARE = 5.0;

    private static final Map<VehicleType, Double> perHourCharges = new HashMap<>();

    static {
        perHourCharges.put(VehicleType.TWO_WHEELER, 10.0);
        perHourCharges.put(VehicleType.THREE_WHEELER, 15.0);
        perHourCharges.put(VehicleType.FOUR_WHEELER, 25.0);
    }

    @Override
    public double calculateFee(Token token, Date exitTime) {
        long parkingDuration = hoursGap(token.getEntryTime(), exitTime);

        return BASE_FARE + (parkingDuration * perHourCharges.get(token.getVehicle().getVehicleType()));
    }

    public static long hoursGap(Date start, Date end) {
        long millis = Duration.between(start.toInstant(), end.toInstant()).toMillis();
        if (millis < 0) {
            throw new IllegalArgumentException("Exit time cannot be before entry time");
        }
        long roundedHours = (long) Math.ceil(millis / 3_600_000.0);
        return Math.max(1L, roundedHours);
    }
}
