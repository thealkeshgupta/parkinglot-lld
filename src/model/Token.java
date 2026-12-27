package model;

import java.util.Date;

public class Token extends BaseEntity {
    private String tokenNumber;
    private Date entryTime;
    private Vehicle vehicle;
    private ParkingSpot assignedSpot;
    private Floor parkingFloor;
    private Gate entryGate;
    private Operator operator;
}
