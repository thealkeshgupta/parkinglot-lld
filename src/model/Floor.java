package model;

import model.enums.FloorStatus;

import java.util.List;

public class Floor extends BaseEntity {
    private String floorName;
    private List<ParkingSpot> parkingSpots;
    private FloorStatus floorStatus;

    public Floor(String floorName, List<ParkingSpot> parkingSpots, FloorStatus floorStatus) {
        this.floorName = floorName;
        this.parkingSpots = parkingSpots;
        this.floorStatus = floorStatus;
    }

    public String getFloorName() {
        return floorName;
    }

    public void setFloorName(String floorName) {
        this.floorName = floorName;
    }

    public List<ParkingSpot> getParkingSpots() {
        return parkingSpots;
    }

    public void setParkingSpots(List<ParkingSpot> parkingSpots) {
        this.parkingSpots = parkingSpots;
    }

    public FloorStatus getFloorStatus() {
        return floorStatus;
    }

    public void setFloorStatus(FloorStatus floorStatus) {
        this.floorStatus = floorStatus;
    }
}
