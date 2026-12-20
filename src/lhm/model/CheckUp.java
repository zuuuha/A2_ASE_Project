package lhm.model;

import java.math.BigDecimal;

public class CheckUp extends BaseMedicalService {

    private final String checkUpType;

    public CheckUp(int id, String checkUpType, String baseCost) {
        super(id, checkUpType, baseCost);
        this.checkUpType = checkUpType;
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost();
    }

    @Override
    public String getServiceDescription() {
        return "Check-up: " + checkUpType;
    }
}
