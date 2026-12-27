package model;

import model.enums.PaymentMode;
import model.enums.PaymentStatus;

import java.util.Date;

public class Payment extends BaseEntity {
    private PaymentMode paymentMode;
    private PaymentStatus paymentStatus;
    private String referenceNumber;
    private Date time;
    private double amount;

    public Payment(PaymentMode paymentMode, PaymentStatus paymentStatus, String referenceNumber, Date time, double amount) {
        this.paymentMode = paymentMode;
        this.paymentStatus = paymentStatus;
        this.referenceNumber = referenceNumber;
        this.time = time;
        this.amount = amount;
    }

    public PaymentMode getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(PaymentMode paymentMode) {
        this.paymentMode = paymentMode;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public Date getTime() {
        return time;
    }

    public void setTime(Date time) {
        this.time = time;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }
}
