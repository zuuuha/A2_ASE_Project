package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import lhm.ocl.OclViolationException.Kind;
import org.junit.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static lhm.TestSupport.*;
import static org.junit.Assert.*;


public class OclConstraintTest {
    private SeedData d;
    private TreatmentCourse planned;  
    private TreatmentCourse active;    

    @Before public void setUp() {
        d = new SeedData();
        planned = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        active = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.LONG_TERM);
        active.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(active), true);
    }

     @Test public void br01_courseNeedsClientAndPractitioner() { //BR01
        assertViolation(Kind.INV, "BR01", () -> new StandardTreatmentCourse(1, null, d.drSmith, LocalDate.now()));
        assertViolation(Kind.INV, "BR01", () -> new StandardTreatmentCourse(1, d.bob, null, LocalDate.now()));
    }

     @Test public void br02_cannotActivateWithoutServices() { //BR02
        assertViolation(Kind.PRE, "BR02", planned::activate);
    }
     @Test public void br02_activateSetsActive() { //BR02
        planned.addService(d.checkup);
        planned.activate();
        assertEquals(CourseStatus.ACTIVE, planned.getStatus());
    }

     @Test public void br03_nullServiceRejected() { //BR03
        assertViolation(Kind.PRE, "BR03", () -> planned.addService(null));
    }
     @Test public void br03_cannotAddToCancelledCourse() { //BR03
        d.system.cancelTreatmentCourse(active, d.bob);
        assertViolation(Kind.PRE, "BR03", () -> active.addService(d.flu));
    }
     @Test public void br03_postConditionServiceIncluded() { //BR03
        int before = planned.getServices().size();
        planned.addService(d.flu);
        assertEquals(before + 1, planned.getServices().size());
        assertTrue(planned.getServices().contains(d.flu));
    }
     @Test public void br03_selectNeedsAtLeastOneService() { //BR03
        assertViolation(Kind.PRE, "BR03", () -> d.system.selectMedicalServices(planned, Arrays.asList()));
    }

     @Test public void br04_allergyBlocksService() { //BR04
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        assertViolation(Kind.PRE, "BR04", () -> c.addService(d.penicillinShot));
    }
     @Test public void br04_allergyCheckIsCaseInsensitive() { //BR04
        d.bob.getMedicalRecord().addAllergy("FLU VACCINE");
        assertViolation(Kind.PRE, "BR04", () -> planned.addService(d.flu));
    }

     @Test public void br05_cannotEstimateEmptyCourse() { //BR05
        assertViolation(Kind.PRE, "BR05", () -> d.system.estimateTreatmentCost(planned));
    }

     @Test public void br06_estimateCanOnlyBeAnsweredOnce() { //BR06
        planned.addService(d.checkup);
        TreatmentEstimate e = d.system.estimateTreatmentCost(planned);
        d.system.recordEstimateAgreement(e, false);
        assertViolation(Kind.PRE, "BR06", () -> d.system.recordEstimateAgreement(e, true));
    }
     @Test public void br06_rejectedEstimateLeavesCoursePlanned() { //BR06
        planned.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(planned), false);
        assertEquals(CourseStatus.PLANNED, planned.getStatus());
    }
     @Test public void br06_agreedEstimateActivatesCourse() { //BR06
        assertEquals(CourseStatus.ACTIVE, active.getStatus());
    }

     @Test public void br07_standardCourseDurationCannotChange() { //BR07
        assertViolation(Kind.PRE, "BR07", () -> planned.updateDetails(5));
    }
     @Test public void br07_durationMustBePositive() { //BR07
        assertViolation(Kind.PRE, "BR07", () -> active.updateDetails(0));
        assertViolation(Kind.PRE, "BR07", () -> active.updateDetails(-3));
    }
     @Test public void br07_postConditionDurationUpdated() { //BR07
        active.updateDetails(1);                      // boundary value 1
        assertEquals(1, active.getEstimatedDuration());
        assertEquals(active.getStartDate().plusMonths(1), active.getExpectedCompletionDate());
    }
     @Test public void br07_cancelledCourseCannotBeEdited() { //BR07
        active.cancel();
        assertViolation(Kind.PRE, "BR07", () -> active.updateDetails(4));
    }

     @Test public void br08_cannotCancelTwice() { //BR08
        active.cancel();
        assertViolation(Kind.PRE, "BR08", active::cancel);
    }
     @Test public void br08_postConditionStatusCancelled() { //BR08
        assertTrue(active.cancel());
        assertEquals(CourseStatus.CANCELLED, active.getStatus());
    }

     @Test public void br09_onlyCancelledCourseCanRestart() { //BR09
        assertViolation(Kind.PRE, "BR09", active::restart);
    }
     @Test public void br09_postConditionActiveWithFee() { //BR09
        active.cancel();
        BigDecimal fee = active.restart();
        assertEquals(CourseStatus.ACTIVE, active.getStatus());
        assertTrue(fee.signum() > 0);
        assertEquals(fee, active.getRestartFee());
    }

     @Test public void br09_courseWithoutServicesCannotRestart() { //BR09
        planned.cancel();                                   // a planned course with no services can be cancelled
        assertViolation(Kind.PRE, "BR09", planned::restart);   // but restarting it would break the BR02 rule
    }

     @Test public void br10_onlyActiveCourseCanComplete() { //BR10
        assertViolation(Kind.PRE, "BR10", () -> planned.recordCompletion(BigDecimal.TEN, LocalDate.now()));
    }
     @Test public void br10_negativeFinalCostRejected() { //BR10
        assertViolation(Kind.PRE, "BR10", () -> active.recordCompletion(new BigDecimal("-0.01"), LocalDate.now()));
    }
     @Test public void br10_zeroFinalCostIsTheBoundaryAndAllowed() { //BR10
        active.recordCompletion(BigDecimal.ZERO, LocalDate.now());
        assertEquals(CourseStatus.COMPLETED, active.getStatus());
    }
     @Test public void br10_completionBeforeStartRejected() { //BR10
        assertViolation(Kind.PRE, "BR10", () -> active.recordCompletion(BigDecimal.TEN, active.getStartDate().minusDays(1)));
    }
     @Test public void br10_postConditionStoresCostAndDate() { //BR10
        LocalDate today = LocalDate.now();
        active.recordCompletion(new BigDecimal("99.5"), today);
        assertEquals(Money.of("99.50"), active.getFinalCost());
        assertEquals(today, active.getActualCompletionDate());
    }

     @Test public void br11_referralCourseNeedsRequest() { //BR11
        assertViolation(Kind.INV, "BR11", () -> new SpecialistReferralCourse(1, d.bob, d.drSmith, LocalDate.now(), null));
    }

     @Test public void br12_contactPractitionerCannotBeAdditional() { //BR12
        assertViolation(Kind.PRE, "BR12", () -> planned.addAdditionalPractitioner(d.drSmith));
    }
     @Test public void br12_noDuplicateAdditionalPractitioners() { //BR12
        planned.addAdditionalPractitioner(d.drJones);
        assertViolation(Kind.PRE, "BR12", () -> planned.addAdditionalPractitioner(d.drJones));
    }
     @Test public void br12_nullPractitionerRejected() { //BR12
        assertViolation(Kind.PRE, "BR12", () -> planned.addAdditionalPractitioner(null));
    }
     @Test public void br12_manyPractitionersAllowed() { //BR12
        planned.addAdditionalPractitioner(d.drJones);
        planned.addAdditionalPractitioner(d.drPatel);
        assertEquals(2, planned.getAdditionalPractitioners().size());
    }

     @Test public void br13_policyPercentagesMustBeInRange() { //BR13
        assertViolation(Kind.INV, "BR13", () -> new InsurancePolicy("P", "X", "-1", "50"));
        assertViolation(Kind.INV, "BR13", () -> new InsurancePolicy("P", "X", "10", "100.01"));
    }

     @Test public void br14_sendingANullNotificationIsRefused() { //BR14
        assertViolation(Kind.PRE, "BR14", () -> d.system.sendNotification(null));
    }
     @Test public void br14_notificationNeedsRecipientAndMessage() { //BR14
        assertViolation(Kind.INV, "BR14", () -> new Notification(1, null, "hi"));
        assertViolation(Kind.INV, "BR14", () -> new Notification(1, d.bob, "  "));
    }

     @Test public void br15_unregisteredClientRejected() { //BR15
        Client stranger = new Client(99, "Stranger", "x", LocalDate.of(2000, 1, 1));
        assertViolation(Kind.PRE, "BR15", () -> d.system.createTreatmentCourse(stranger, d.drSmith, CourseType.STANDARD));
    }
     @Test public void br15_unregisteredPractitionerRejected() { //BR15
        Practitioner stranger = new Practitioner(98, "Dr X", "x", "GP");
        assertViolation(Kind.PRE, "BR15", () -> d.system.createTreatmentCourse(d.bob, stranger, CourseType.STANDARD));
    }
     @Test public void br15_postConditionNewCourseIsPlannedAndLinked() { //BR15
        int before = d.system.listTreatmentCourses().size();
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drPatel, CourseType.STANDARD);
        assertEquals(CourseStatus.PLANNED, c.getStatus());
        assertTrue(d.alice.getCourses().contains(c));
        assertEquals(before + 1, d.system.listTreatmentCourses().size());
    }

     @Test public void br16_requestNeedsHospitalAndDetails() { //BR16
        assertViolation(Kind.INV, "BR16", () -> new SpecialistTreatmentRequest(1, null, "details"));
        assertViolation(Kind.INV, "BR16", () -> new SpecialistTreatmentRequest(1, d.stMarys, ""));
    }
     @Test public void br16_courseNeedsAReceivedRequest() { //BR16
        SpecialistTreatmentRequest r = new SpecialistTreatmentRequest(2, d.stMarys, "needs knee review");
        assertViolation(Kind.PRE, "BR16", () -> d.system.createSpecialistCourse(r, d.bob, d.drPatel));
    }
     @Test public void br16_postConditionRequestRecorded() { //BR16
        SpecialistTreatmentRequest r = d.system.receiveSpecialistTreatmentRequest(
                new SpecialistTreatmentRequest(3, d.stMarys, "needs knee review"));
        assertEquals("RECEIVED", r.getRequestStatus());
    }

     @Test public void br17_userNeedsIdAndName() { //BR17
        assertViolation(Kind.INV, "BR17", () -> new Practitioner(0, "Dr Y", "x", "GP"));
        assertViolation(Kind.INV, "BR17", () -> new Practitioner(5, "", "x", "GP"));
    }

     @Test public void br18_dateOfBirthCannotBeInFuture() { //BR18
        assertViolation(Kind.INV, "BR18", () -> new Client(7, "Time Traveller", "x", LocalDate.now().plusDays(1)));
        expectNoThrow(() -> new Client(8, "Newborn", "x", LocalDate.now()));   // boundary: today
    }

     @Test public void br19_baseCostCannotBeNegative() { //BR19
        assertViolation(Kind.INV, "BR19", () -> new CheckUp(1, "bad", "-5.00"));
        expectNoThrow(() -> new CheckUp(2, "free", "0.00"));
    }

     @Test public void br20_activeCourseMustKeepOneService() { //BR20
        assertViolation(Kind.PRE, "BR20", () -> active.removeService(d.checkup));
    }
     @Test public void br20_cannotRemoveServiceThatIsNotThere() { //BR20
        assertViolation(Kind.PRE, "BR20", () -> planned.removeService(d.surgery));
    }
     @Test public void br20_plannedCourseMayBecomeEmpty() { //BR20
        planned.addService(d.flu);
        planned.removeService(d.flu);
        assertTrue(planned.getServices().isEmpty());
    }

     @Test public void br22_clientMayCancelOwnCourse() { //BR22
        d.system.cancelTreatmentCourse(planned, d.bob);
        assertEquals(CourseStatus.CANCELLED, planned.getStatus());
    }
     @Test public void br22_contactPractitionerMayCancel() {
        d.system.cancelTreatmentCourse(planned, d.drSmith);
        assertEquals(CourseStatus.CANCELLED, planned.getStatus());
    }
     @Test public void br22_additionalPractitionerMayUpdateLongTermCourse() {
        active.addAdditionalPractitioner(d.drJones);
        d.system.updateTreatmentCourse(active, 9, d.drJones);
        assertEquals(9, active.getEstimatedDuration());
    }
     @Test public void br22_otherClientCannotCancel() {
        assertViolation(Kind.PRE, "BR22", () -> d.system.cancelTreatmentCourse(planned, d.alice));
        assertEquals(CourseStatus.PLANNED, planned.getStatus());
    }
     @Test public void br22_uninvolvedPractitionerCannotUpdate() {
        assertViolation(Kind.PRE, "BR22", () -> d.system.updateTreatmentCourse(active, 9, d.drJones));
        assertEquals(3, active.getEstimatedDuration());
    }
     @Test public void br22_nullActorIsRefused() {
        assertViolation(Kind.PRE, "BR22", () -> d.system.cancelTreatmentCourse(planned, null));
    }

     @Test public void br21_listContainsEveryCourse() { //BR21
        assertEquals(2, d.system.listTreatmentCourses().size());
    }

    /* multiplicities */ @Test public void multiplicity_clientHasZeroOrMoreCoursesAndOneRecord() {
        assertEquals(0, d.alice.getCourses().size());
        assertNotNull(d.alice.getMedicalRecord());
    }

     @Test public void br23_standardTotalEqualsCollectSumOfServiceCosts() { //BR23
        planned.addService(d.surgery);
        planned.addService(d.flu);
        BigDecimal sum = BigDecimal.ZERO;                                   
        for (MedicalService s : planned.getServices()) sum = sum.add(s.calculateCost());
        assertEquals(0, planned.calculateTotalCost().compareTo(sum));
        assertEquals(Money.of("2540.00"), planned.calculateTotalCost());    // 2500.00 + 40.00
    }

     @Test public void br24_activeCoursesIsTheSelectionOfStatusActive() { //BR24
        TreatmentCourse another = d.system.createTreatmentCourse(d.bob, d.drPatel, CourseType.STANDARD);   // stays PLANNED
        assertEquals(Arrays.asList(active), d.bob.activeCourses());
        assertFalse(d.bob.activeCourses().contains(another));
        assertTrue(d.alice.activeCourses().isEmpty());
    }
     @Test public void br24_aCancelledCourseLeavesTheActiveList() { //BR24
        d.system.cancelTreatmentCourse(active, d.bob);
        assertTrue(d.bob.activeCourses().isEmpty());
    }

     @Test public void br25_isLongTermMatchesTheClassForAllThreeCourseTypes() { //BR25
        SpecialistTreatmentRequest r = d.system.receiveSpecialistTreatmentRequest(new SpecialistTreatmentRequest(9, d.stMarys, "x"));
        assertFalse(planned.isLongTerm());
        assertTrue(active.isLongTerm());
        assertFalse(d.system.createSpecialistCourse(r, d.bob, d.drPatel).isLongTerm());
    }
     @Test public void br25_aSubclassThatLiesAboutBeingLongTermIsRejected() {
        assertViolation(Kind.INV, "BR25", () -> new TreatmentCourse(77, d.bob, d.drSmith, LocalDate.now(), 0) {
            @Override public BigDecimal calculateTotalCost() { return Money.ZERO; }
            @Override public boolean isLongTerm() { return true; }          
        });
        assertEquals(0, d.bob.getCourses().size() - 2);                      // only planned + active exist
    }

     @Test public void br26_implementorReturningNegativeCostBreaksTheInterfaceContract() { //BR26
        MedicalService rogue = new MedicalService() {                        
            public BigDecimal calculateCost() { return new BigDecimal("-1.00"); }
            public String getServiceDescription() { return "rogue"; }
            public String getName() { return "rogue"; }
        };
        planned.addService(rogue);
        assertViolation(Kind.POST, "BR26", planned::calculateTotalCost);
    }
     @Test public void br26_zeroCostIsTheBoundaryAndAllowed() {
        planned.addService(new CheckUp(50, "free screening", "0.00"));
        assertEquals(Money.of("0.00"), planned.calculateTotalCost());
    }
}
