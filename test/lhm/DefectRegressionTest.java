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

public class DefectRegressionTest {

    private SeedData d;

    @Before
    public void setUp() {
        d = new SeedData();
    }

    private TreatmentCourse plannedWithService(CourseType type) {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, type);
        d.system.selectMedicalServices(c, Arrays.asList(d.checkup));
        return c;
    }

    @Test
    public void d02_agreementToClosedCourseIsRefusedBeforeAnyStateChanges() { //D02 
        TreatmentCourse c = plannedWithService(CourseType.STANDARD);
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        c.cancel();
        assertViolation(Kind.PRE, "BR06", () -> d.system.recordEstimateAgreement(e, true));
        assertFalse("the estimate must stay unanswered when the pre-condition fails", e.hasResponse());
        assertEquals(CourseStatus.CANCELLED, c.getStatus());
    }

    @Test
    public void d03_cannotEstimateAClosedCourse() { //D03
        TreatmentCourse c = plannedWithService(CourseType.STANDARD);
        c.activate();
        c.recordCompletion(new BigDecimal("80.00"), LocalDate.now());
        assertViolation(Kind.PRE, "BR05", () -> d.system.estimateTreatmentCost(c));
    }

    @Test
    public void d04_cannotRemoveServiceFromCompletedCourse() { //D04
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        d.system.selectMedicalServices(c, Arrays.asList(d.checkup, d.consult));
        c.activate();
        c.recordCompletion(new BigDecimal("230.00"), LocalDate.now());
        assertViolation(Kind.PRE, "BR20", () -> c.removeService(d.consult));
        assertEquals(2, c.getServices().size());
    }

    @Test
    public void d05_failedReferralCourseLeavesNoGhostCourse() { //D05
        expectThrows(RuntimeException.class,
                () -> new SpecialistReferralCourse(1, d.bob, d.drPatel, LocalDate.now(), null));
        assertEquals(0, d.bob.getCourses().size());
        assertEquals(0, d.drPatel.getCourses().size());
    }

    @Test
    public void d06_nullArgumentsAreOclViolationsNotCrashes() { //D06
        assertViolation(Kind.PRE, "BR03", () -> d.system.selectMedicalServices(null, Arrays.asList(d.checkup)));
        assertViolation(Kind.PRE, "BR15", () -> d.system.createTreatmentCourse(d.bob, d.drSmith, null));
        assertViolation(Kind.PRE, "BR06", () -> d.system.recordEstimateAgreement(null, true));
        assertViolation(Kind.INV, "BR01", () -> new StandardTreatmentCourse(1, d.bob, d.drSmith, null));
    }

    @Test
    public void d07_samePersonCannotBeRegisteredTwice() { //D07
        assertViolation(Kind.PRE, "BR15", () -> d.system.registerClient(d.alice));
        assertViolation(Kind.PRE, "BR15", () -> d.system.registerPractitioner(d.drSmith));
        assertEquals(2, d.system.getClients().size());
    }
}
