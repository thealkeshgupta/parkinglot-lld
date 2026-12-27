package model;

import model.enums.BillStatus;

import java.util.Date;
import java.util.List;

public class Bill extends BaseEntity {
    private String billNumber;
    private Token token;
    private Date exitTime;
    private double amount;
    private Gate exitGate;
    private Operator operator;
    private BillStatus billStatus;
    private List<Payment> payments;

    public Bill(String billNumber, Token token, Date exitTime, double amount, Gate exitGate, Operator operator, BillStatus billStatus, List<Payment> payments) {
        this.billNumber = billNumber;
        this.token = token;
        this.exitTime = exitTime;
        this.amount = amount;
        this.exitGate = exitGate;
        this.operator = operator;
        this.billStatus = billStatus;
        this.payments = payments;
    }

    public String getBillNumber() {
        return billNumber;
    }

    public void setBillNumber(String billNumber) {
        this.billNumber = billNumber;
    }

    public Token getToken() {
        return token;
    }

    public void setToken(Token token) {
        this.token = token;
    }

    public Date getExitTime() {
        return exitTime;
    }

    public void setExitTime(Date exitTime) {
        this.exitTime = exitTime;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Gate getExitGate() {
        return exitGate;
    }

    public void setExitGate(Gate exitGate) {
        this.exitGate = exitGate;
    }

    public Operator getOperator() {
        return operator;
    }

    public void setOperator(Operator operator) {
        this.operator = operator;
    }

    public BillStatus getBillStatus() {
        return billStatus;
    }

    public void setBillStatus(BillStatus billStatus) {
        this.billStatus = billStatus;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }
}
