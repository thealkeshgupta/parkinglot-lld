package controller;

import dto.request.IssueBillRequestDTO;
import dto.response.IssueBillResponseDTO;
import model.Bill;
import service.BillService;

public class BillController {
    private final BillService billService;

    public BillController(BillService billService) {
        this.billService = billService;
    }

    public IssueBillResponseDTO generateBill(IssueBillRequestDTO request){
        Bill bill = billService.generateBill(request);
        return new IssueBillResponseDTO(
                bill.getBillNumber(),
                bill.getToken().getTokenNumber(),
                bill.getExitTime(),
                bill.getAmount(),
                bill.getBillStatus().toString(),
                bill.getExitGate().getGateName()
        );

    }
}
