package dto.request;

public class IssueBillRequestDTO {
    private String tokenNumber;
    private String gateName;

    public IssueBillRequestDTO(String tokenNumber, String gateName) {
        this.tokenNumber = tokenNumber;
        this.gateName = gateName;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
    }

    public String getGateName() {
        return gateName;
    }

    public void setGateName(String gateName) {
        this.gateName = gateName;
    }

    @Override
    public String toString() {
        return "IssueBillRequestDTO{" +
                "tokenNumber='" + tokenNumber + '\'' +
                ", gateName='" + gateName + '\'' +
                '}';
    }
}
