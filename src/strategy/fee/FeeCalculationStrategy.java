package strategy.fee;

import model.Token;

import java.util.Date;

public interface FeeCalculationStrategy {
    double calculateFee(Token token, Date exitTime);
}
