package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;
import static lhm.TestSupport.*;


public class CostCalculationTest {
    private SeedData d;

    @Before public void setUp() { d = new SeedData(); }

    @Test public void estimateWithoutInsuranceHasNoSurchargeOrCover() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.consult);
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        assertEquals(Money.of("150.00"), e.getEstimatedAmount());
        assertEquals(Money.of("0.00"), e.getInsuranceCovered());
        assertEquals(Money.of("150.00"), e.getClientPays());
    }

    @Test public void estimateWithInsuranceAppliesSurchargeThenCover() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        d.system.selectMedicalServices(c, Arrays.asList(d.consult, d.surgery, d.flu));      // 2690.00
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        assertEquals(Money.of("2959.00"), e.getEstimatedAmount());                  // +10%
        assertEquals(Money.of("2367.20"), e.getInsuranceCovered());                 // 80%
        assertEquals(Money.of("591.80"),  e.getClientPays());
    }

    @Test public void clientShareAndInsuranceShareAlwaysAddUp() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        c.addService(d.flu);
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        assertEquals(0, e.getClientPays().add(e.getInsuranceCovered()).compareTo(e.getEstimatedAmount()));
    }

    @Test public void policyBoundaryValuesAreAccepted() {
        expectNoThrow(() -> new InsurancePolicy("P0", "X", "0", "0"));
        expectNoThrow(() -> new InsurancePolicy("P1", "X", "100", "100"));
    }

    @Test public void fullCoverLeavesClientPayingNothing() {
        d.bob.setInsurancePolicy(new InsurancePolicy("P2", "X", "0", "100"));
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        assertEquals(Money.of("0.00"), d.system.estimateTreatmentCost(c).getClientPays());
    }

    @Test public void longTermCostGrowsWithDuration() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drPatel, CourseType.LONG_TERM);
        c.addService(d.checkup);
        assertEquals(Money.of("155.00"), c.calculateTotalCost());
        d.system.updateTreatmentCourse(c, 12, c.getContactPractitioner());
        assertEquals(Money.of("380.00"), c.calculateTotalCost());                   // 80 + 12 x 25
    }

    @Test public void specialistCourseAddsProviderCharge() {
        SpecialistTreatmentRequest r = d.system.receiveSpecialistTreatmentRequest(
                new SpecialistTreatmentRequest(1, d.stMarys, "knee"));
        SpecialistReferralCourse c = d.system.createSpecialistCourse(r, d.bob, d.drPatel);
        c.addService(d.consult);
        assertEquals(Money.of("180.00"), c.calculateTotalCost());                   // 150 + 20%
        assertEquals("St Mary's Hospital", c.getReferringHospital());
    }

    @Test public void restartAddsTheFixedFee() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        d.system.cancelTreatmentCourse(c, c.getClient());
        assertEquals(Money.of("50.00"), d.system.restartTreatmentCourse(c));
    }
}
