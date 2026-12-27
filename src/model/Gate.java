package model;

import model.enums.GateStatus;
import model.enums.GateType;

public class Gate extends BaseEntity {
    private String gateName;
    private GateType gateType;
    private Operator operator;
    private GateStatus gateStatus;
}
