package lhm.model;

import java.math.BigDecimal;

public class Consultation extends BaseMedicalService {

    private final String consultationType;

    public Consultation(int id, String consultationType, String baseCost) {
        super(id, consultationType, baseCost);
        this.consultationType = consultationType;
    }

    @Override
    public BigDecimal calculateCost() {
        return getBaseCost();
    }

    @Override
    public String getServiceDescription() {
        return "Consultation: " + consultationType;
    }
}
