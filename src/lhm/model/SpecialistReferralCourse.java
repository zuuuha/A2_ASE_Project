package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;
import java.time.LocalDate;


public class SpecialistReferralCourse extends TreatmentCourse {
    public static final BigDecimal PROVIDER_CHARGE_PERCENT = new BigDecimal("20");

    private final SpecialistTreatmentRequest request;

    /*public SpecialistReferralCourse(int id, Client c, Practitioner p, LocalDate start, SpecialistTreatmentRequest request) {
        super(id, c, p, start, 0);
        Ocl.inv(request != null, "BR11", "a referral course needs a specialist request");
        this.request = request;
    }*/ // commented this section to fix failed test.
    
    public SpecialistReferralCourse(int id, Client c, Practitioner p, LocalDate start, SpecialistTreatmentRequest request) {
    super(id, c, p, start, validateRequest(request));  //new constrcutor to fix the error D05
    this.request = request;
}

    private static int validateRequest(SpecialistTreatmentRequest request) {
        Ocl.inv(request != null, "BR11", "a referral course needs a specialist request");
        return 0;
    }


    public void recordReferral() { request.recordRequest(); }
    public String getReferringHospital() { return request.getHospital().getHospitalName(); }

    @Override public BigDecimal calculateTotalCost() {
        BigDecimal base = sumOfServices();
        return Money.round(base.add(Money.percentOf(base, PROVIDER_CHARGE_PERCENT)));
    }
    @Override public boolean isLongTerm() { return false; }
}
