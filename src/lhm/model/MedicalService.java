package lhm.model;

import java.math.BigDecimal;

public interface MedicalService {
    BigDecimal calculateCost();
    String getServiceDescription();
    String getName();
}


