package controller;

import dto.request.IssueTicketRequestDTO;
import dto.response.IssueTicketResponseDTO;
import model.Token;
import service.TokenService;

public class TokenController {
    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    public IssueTicketResponseDTO issueToken(IssueTicketRequestDTO request){
        Token token = tokenService.issueToken(request);
        return new IssueTicketResponseDTO(
                token .getTokenNumber(),
                token.getEntryTime(),
                token.getParkingFloor().getFloorName(),
                token.getAssignedSpot().getSpotNumber(),
                token.getEntryGate().getGateName());
    }
}
