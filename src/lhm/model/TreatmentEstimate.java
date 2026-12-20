package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;
import java.time.LocalDate;


public final class TreatmentEstimate {
    private final int estimateId;
    private final TreatmentCourse course;
    private final LocalDate estimateDate = LocalDate.now();
    private BigDecimal estimatedAmount = Money.ZERO;
    private BigDecimal insuranceCovered = Money.ZERO;
    private BigDecimal clientPays = Money.ZERO;
    private Boolean agreementStatus;   // null = client has not answered yet

    // context TreatmentEstimate::TreatmentEstimate(course)
    //   pre BR05: course.services->notEmpty() and course.canBeModified()
    public TreatmentEstimate(int estimateId, TreatmentCourse course) {
        //Ocl.pre(course != null && !course.getServices().isEmpty(), "BR05", "cannot estimate a course with no services"); //commented to fix the failed test
        Ocl.pre(course != null && course.canBeModified() && !course.getServices().isEmpty(), 
        "BR05", "cannot estimate a closed course or a course with no services");  //to fix the D03 error
        this.estimateId = estimateId;
        this.course = course;
        calculateTotal();
        course.addEstimate(this);
    }

    // context TreatmentEstimate::calculateTotal() : Decimal
    //   post BR05: self.clientPays + self.insuranceCovered = self.estimatedAmount
    public BigDecimal calculateTotal() {
        BigDecimal base = course.calculateTotalCost();
        InsurancePolicy policy = course.getClient().getInsurancePolicy();
        BigDecimal surcharge = (policy == null) ? Money.ZERO : policy.calculateSurcharge(base);
        estimatedAmount = Money.round(base.add(surcharge));
        insuranceCovered = (policy == null) ? Money.ZERO : Money.percentOf(estimatedAmount, policy.getCoveragePercent());
        clientPays = Money.round(estimatedAmount.subtract(insuranceCovered));
        Ocl.post(clientPays.add(insuranceCovered).compareTo(estimatedAmount) == 0, "BR05", "split does not add up");
        return estimatedAmount;
    }

    // context TreatmentEstimate::recordAgreement(agreed : Boolean)
    //   pre BR06: self.agreementStatus.oclIsUndefined()
    //   post BR06: self.agreementStatus = agreed
    public void recordAgreement(boolean agreed) {
        Ocl.pre(agreementStatus == null, "BR06", "the client has already answered this estimate");
        agreementStatus = agreed;
        Ocl.post(agreementStatus == agreed, "BR06", "agreement not stored");
    }

    public boolean checkAgreementStatus() { return Boolean.TRUE.equals(agreementStatus); }
    public boolean hasResponse()          { return agreementStatus != null; }

    public int getEstimateId()              { return estimateId; }
    public TreatmentCourse getCourse()      { return course; }
    public LocalDate getEstimateDate()      { return estimateDate; }
    public BigDecimal getEstimatedAmount()  { return estimatedAmount; }
    public BigDecimal getInsuranceCovered() { return insuranceCovered; }
    public BigDecimal getClientPays()       { return clientPays; }
}
