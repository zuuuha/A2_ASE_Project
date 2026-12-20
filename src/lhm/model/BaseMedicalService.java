package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;

public abstract class BaseMedicalService implements MedicalService {

    private final int serviceId;
    private final String name;
    private final BigDecimal baseCost;

    protected BaseMedicalService(int serviceId, String name, String baseCost) {
        this.serviceId = serviceId;
        this.name = name;
        this.baseCost = Money.of(baseCost);
        // context MedicalService inv BR19: self.baseCost >= 0
        Ocl.inv(this.baseCost.signum() >= 0, "BR19", "base cost cannot be negative");
    }

    protected BigDecimal getBaseCost() {
        return baseCost;
    }

    public int getServiceId() {
        return serviceId;
    }

    @Override
    public String getName() {
        return name;
    }
}
