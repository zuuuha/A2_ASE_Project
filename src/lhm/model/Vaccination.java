package lhm.model;

import java.math.BigDecimal;

public class Vaccination extends BaseMedicalService {

    private final String vaccineName;
    private final BigDecimal additionalFee;

    public Vaccination(int id, String vaccineName, String baseCost, String additionalFee) {
        super(id, vaccineName, baseCost);
        this.vaccineName = vaccineName;
        this.additionalFee = Money.of(additionalFee);
    }

    @Override
    public BigDecimal calculateCost() {
        return Money.round(getBaseCost().add(additionalFee));
    }

    @Override
    public String getServiceDescription() {
        return "Vaccination: " + vaccineName;
    }
}
