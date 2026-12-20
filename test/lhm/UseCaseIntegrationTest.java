package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import org.junit.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class UseCaseIntegrationTest {

    private SeedData d;

    @Before
    public void setUp() {
        d = new SeedData();
    }

    @Test
    public void mainSuccessScenario() {
        MedicalRecord rec = d.system.retrieveMedicalHistory(d.alice);
        assertEquals(Arrays.asList("penicillin"), rec.analyseAllergies());

        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        d.system.selectMedicalServices(c, Arrays.asList(d.consult, d.surgery));

        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        d.system.recordEstimateAgreement(e, true);
        assertEquals(CourseStatus.ACTIVE, c.getStatus());

        d.system.recordTreatmentCompletion(c, new BigDecimal("2900.00"), LocalDate.now());
        assertEquals(CourseStatus.COMPLETED, c.getStatus());
        assertEquals(Money.of("2900.00"), c.getFinalCost());
    }

    @Test
    public void alternativeFlowClientRejectsEstimate() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.surgery);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), false);
        assertEquals(CourseStatus.PLANNED, c.getStatus());
        assertTrue(d.system.getNotifications().isEmpty());
    }

    @Test
    public void cancelThenRestartThenComplete() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        d.system.cancelTreatmentCourse(c, c.getClient());
        d.system.restartTreatmentCourse(c);
        d.system.recordTreatmentCompletion(c, new BigDecimal("130.00"), LocalDate.now());
        assertEquals(CourseStatus.COMPLETED, c.getStatus());
    }

    @Test
    public void agreementNotifiesClientAndContactPractitioner() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        List<Notification> ns = d.system.getNotifications();
        assertEquals(2, ns.size());
        assertTrue(ns.stream().allMatch(n -> n.getNotificationStatus().equals("SENT")));
    }

    @Test
    public void changesNotifyAdditionalPractitionersToo() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.LONG_TERM);
        c.addService(d.checkup);
        c.addAdditionalPractitioner(d.drJones);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        int before = d.system.getNotifications().size();
        d.system.updateTreatmentCourse(c, 8, c.getContactPractitioner());
        assertEquals(before + 3, d.system.getNotifications().size());   // client + contact + 1 additional
    }

    @Test
    public void specialistReferralScenario() {
        SpecialistTreatmentRequest r = d.system.receiveSpecialistTreatmentRequest(
                new SpecialistTreatmentRequest(7, d.stMarys, "Needs knee specialist"));
        SpecialistReferralCourse c = d.system.createSpecialistCourse(r, d.bob, d.drPatel);
        d.system.selectMedicalServices(c, Arrays.asList(d.consult));
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
        assertTrue(d.system.listTreatmentCourses().contains(c));
    }

    @Test
    public void siteManagerCanListAllCourses() {
        d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        d.system.createTreatmentCourse(d.bob, d.drPatel, CourseType.LONG_TERM);
        assertEquals(2, d.system.listTreatmentCourses().size());
    }

    @Test
    public void seedDataIsComplete() {
        assertEquals(2, d.system.getClients().size());
        assertEquals(3, d.system.getPractitioners().size());
        assertEquals(1, d.alice.getMedicalRecord().retrieveHistory().size());
        assertNotNull(d.alice.getInsurancePolicy());
        assertNull(d.bob.getInsurancePolicy());
    }
}
