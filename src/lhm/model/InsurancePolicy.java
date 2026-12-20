package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;

public class InsurancePolicy {

    private final String policyNo;
    private final String insurerName;
    private final BigDecimal surchargePercent;
    private final BigDecimal coveragePercent;

    public InsurancePolicy(String policyNo, String insurerName, String surchargePercent, String coveragePercent) {
        this.policyNo = policyNo;
        this.insurerName = insurerName;
        this.surchargePercent = new BigDecimal(surchargePercent);
        this.coveragePercent = new BigDecimal(coveragePercent);
        // context InsurancePolicy inv BR13: surcharge >= 0 and surcharge <= 100 and coverage >= 0 and coverage <= 100
        Ocl.inv(inRange(this.surchargePercent) && inRange(this.coveragePercent), "BR13",
                "surcharge and coverage must be between 0 and 100");
    }

    private static boolean inRange(BigDecimal v) {
        return v.compareTo(BigDecimal.ZERO) >= 0 && v.compareTo(new BigDecimal("100")) <= 0;
    }

    public BigDecimal calculateSurcharge(BigDecimal base) {
        return Money.percentOf(base, surchargePercent);
    }

    public BigDecimal getCoveragePercent() {
        return coveragePercent;
    }

    public BigDecimal getSurchargePercent() {
        return surchargePercent;
    }

    public String getPolicyNo() {
        return policyNo;
    }

    public String getInsurerName() {
        return insurerName;
    }
}
