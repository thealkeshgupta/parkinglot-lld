package dto.request;

import model.enums.VehicleType;

public class IssueTicketRequestDTO {
    private String ownerName;
    private String vehicleNumber;
    private VehicleType vehicleType;
    private String gateName;

    public IssueTicketRequestDTO(String ownerName, String vehicleNumber, VehicleType vehicleType, String gateName) {
        this.ownerName = ownerName;
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.gateName = gateName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getGateName() {
        return gateName;
    }

    public void setGateName(String gateName) {
        this.gateName = gateName;
    }

    @Override
    public String toString() {
        return "IssueTicketRequestDTO{" +
                "ownerName='" + ownerName + '\'' +
                ", vehicleNumber='" + vehicleNumber + '\'' +
                ", vehicleType=" + vehicleType +
                ", gateName='" + gateName + '\'' +
                '}';
    }
}
