package model;

import java.util.Date;

public class Operator extends BaseEntity {
    private String employeeName;
    private String email;
    private Date shiftStart;
    private Date shiftEnd;

    public Operator(String employeeName, String email, Date shiftStart, Date shiftEnd) {
        this.employeeName = employeeName;
        this.email = email;
        this.shiftStart = shiftStart;
        this.shiftEnd = shiftEnd;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Date getShiftStart() {
        return shiftStart;
    }

    public void setShiftStart(Date shiftStart) {
        this.shiftStart = shiftStart;
    }

    public Date getShiftEnd() {
        return shiftEnd;
    }

    public void setShiftEnd(Date shiftEnd) {
        this.shiftEnd = shiftEnd;
    }
}
