package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import org.junit.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import static lhm.TestSupport.*;
import static org.junit.Assert.*;

public class ModelBehaviourTest {

    private SeedData d;

    @Before
    public void setUp() {
        d = new SeedData();
    }

    @Test
    public void everyImplementorDescribesItselfThroughTheInterface() {
        MedicalService[] all = {d.surgery, d.flu, d.consult, d.checkup};
        String[] expected = {"Operation: Knee surgery (HIGH complexity)", "Vaccination: Flu vaccine",
            "Consultation: Specialist consultation", "Check-up: Annual check-up"};
        for (int i = 0; i < all.length; i++) {
            assertEquals(expected[i], all[i].getServiceDescription());
            assertFalse(all[i].getName().trim().isEmpty());
        }
    }

    @Test
    public void courseDetailsSummariseStatusPeopleAndTotal() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        String text = c.getCourseDetails();
        assertTrue(text, text.contains("PLANNED") && text.contains("Bob Green") && text.contains("Dr Smith") && text.contains("80.00"));
    }

    @Test
    public void notificationMovesFromPendingToSentAndKeepsItsContent() {
        Notification n = new Notification(1, d.bob, "Hello Bob");
        assertEquals("PENDING", n.getNotificationStatus());
        assertNull(n.getSentDate());
        n.send();
        assertEquals("SENT", n.getNotificationStatus());
        assertEquals(LocalDate.now(), n.getSentDate());
        assertEquals("Hello Bob", n.getMessage());
        assertSame(d.bob, n.getRecipient());
        assertEquals(1, n.getNotificationId());
    }

    @Test
    public void estimateRemembersItsCourseAndAnswer() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.consult);
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        assertFalse(e.hasResponse());
        assertFalse(e.checkAgreementStatus());
        d.system.recordEstimateAgreement(e, true);
        assertTrue(e.hasResponse() && e.checkAgreementStatus());
        assertSame(c, e.getCourse());
        assertEquals(LocalDate.now(), e.getEstimateDate());
        assertTrue(c.getEstimates().contains(e));
        assertTrue(e.getEstimateId() >= 5000);
    }

    @Test
    public void referralCourseRecordsTheRequestAndNamesTheHospital() {
        SpecialistTreatmentRequest r = new SpecialistTreatmentRequest(4, d.stMarys, "Needs knee specialist");
        SpecialistReferralCourse c = new SpecialistReferralCourse(1, d.bob, d.drPatel, LocalDate.now(), r);
        assertEquals("NEW", r.getRequestStatus());
        c.recordReferral();
        assertEquals("RECEIVED", r.getRequestStatus());
        assertEquals("St Mary's Hospital", c.getReferringHospital());
        assertEquals(4, r.getRequestId());
        assertEquals("Needs knee specialist", r.getRequestDetails());
        assertEquals(LocalDate.now(), r.getRequestDate());
        assertSame(d.stMarys, r.getHospital());
        assertEquals(1, d.stMarys.getHospitalId());
        assertEquals("referrals@stmarys.nhs", d.stMarys.getContactDetails());
    }

    @Test
    public void longTermUpdateDurationMethodDelegatesToUpdateDetails() {
        LongTermTreatmentCourse c = new LongTermTreatmentCourse(7, d.bob, d.drSmith, LocalDate.now(), 2);
        assertTrue(c.updateDuration(5));
        assertEquals(5, c.getEstimatedDuration());
    }

    @Test
    public void medicalRecordKeepsHistoryAllergiesAndUpdateDate() {
        MedicalRecord r = d.bob.getMedicalRecord();
        r.addHistoryEntry("2024: check-up");
        r.addAllergy("Latex");
        assertEquals(2, r.retrieveHistory().size());
        assertTrue(r.isAllergicTo("LATEX"));
        assertEquals(LocalDate.now(), r.getLastUpdated());
        assertEquals(2, r.getRecordId());
        expectThrows(UnsupportedOperationException.class, () -> r.retrieveHistory().add("hack"));   // encapsulation
    }

    @Test
    public void usersExposeTheirIdentityAndPeopleKnowTheirCourses() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        assertEquals(10, d.drSmith.getUserId());
        assertEquals("Surgeon", d.drSmith.getSpeciality());
        assertEquals("smith@lhm.uk", d.drSmith.getContactDetails());
        assertTrue(d.drSmith.getCourses().contains(c));
        assertEquals(LocalDate.of(1990, 5, 12), d.alice.getDateOfBirth());
        assertEquals("POL-100", d.alice.getInsurancePolicy().getPolicyNo());
        assertEquals("AXA Health", d.alice.getInsurancePolicy().getInsurerName());
        assertEquals(0, new BigDecimal("10").compareTo(d.alice.getInsurancePolicy().getSurchargePercent()));
    }

    @Test
    public void encapsulationCourseCollectionsCannotBeChangedFromOutside() {
        final TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        expectThrows(UnsupportedOperationException.class, () -> c.getServices().add(d.flu));
        expectThrows(UnsupportedOperationException.class, () -> d.bob.getCourses().clear());
    }
}
