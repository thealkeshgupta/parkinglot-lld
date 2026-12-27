package model;

import model.enums.FloorStatus;

import java.util.List;

public class Floor extends BaseEntity {
    private String floorName;
    private List<ParkingSpot> parkingSpots;
    private FloorStatus floorStatus;
}
