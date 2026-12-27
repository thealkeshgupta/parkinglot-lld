package dto.response;

import java.util.Date;

public class IssueBillResponseDTO {
     private String billNumber;
     private String tokenNumber;
     private Date exitTime;
     private Double amount;
     private String billStatus;
     private String exitGate;

    public IssueBillResponseDTO(String billNumber, String tokenNumber, Date exitTime, Double amount, String billStatus, String exitGate) {
        this.billNumber = billNumber;
        this.tokenNumber = tokenNumber;
        this.exitTime = exitTime;
        this.amount = amount;
        this.billStatus = billStatus;
        this.exitGate = exitGate;
    }

    public String getBillNumber() {
        return billNumber;
    }

    public void setBillNumber(String billNumber) {
        this.billNumber = billNumber;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
    }

    public Date getExitTime() {
        return exitTime;
    }

    public void setExitTime(Date exitTime) {
        this.exitTime = exitTime;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getBillStatus() {
        return billStatus;
    }

    public void setBillStatus(String billStatus) {
        this.billStatus = billStatus;
    }

    public String getExitGate() {
        return exitGate;
    }

    public void setExitGate(String exitGate) {
        this.exitGate = exitGate;
    }

    @Override
    public String toString() {
        return "IssueBillResponseDTO{" +
                "billNumber='" + billNumber + '\'' +
                ", tokenNumber='" + tokenNumber + '\'' +
                ", exitTime=" + exitTime +
                ", amount=" + amount +
                ", billStatus='" + billStatus + '\'' +
                ", exitGate='" + exitGate + '\'' +
                '}';
    }
}
