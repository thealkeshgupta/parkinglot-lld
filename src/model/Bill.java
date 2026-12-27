package model;

import model.enums.BillStatus;

import java.util.Date;
import java.util.List;

public class Bill extends BaseEntity {
    private Token token;
    private Date exitTime;
    private double amount;
    private Gate exitGate;
    private Operator operator;
    private BillStatus billStatus;
    private List<Payment> payments;
}
