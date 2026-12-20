package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import lhm.ocl.OclViolationException;
import org.junit.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static lhm.TestSupport.*;
import static org.junit.Assert.*;

public class RobustnessTest {
    private SeedData d;

    @Before public void setUp() { d = new SeedData(); }

    @Test public void repeatingTheSameServiceThreeTimesIsPricedThreeTimes() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        for (int i = 0; i < 3; i++) c.addService(d.checkup);
        assertEquals(3, c.getServices().size());
        assertEquals(Money.of("240.00"), c.calculateTotalCost());
    }

    @Test public void repeatingAnIllegalActionIsRejectedEveryTime() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.checkup);
        d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        c.cancel();
        for (int i = 0; i < 3; i++) assertViolation(OclViolationException.Kind.PRE, "BR08", c::cancel);
        assertEquals(CourseStatus.CANCELLED, c.getStatus());       // state unchanged by the failed attempts
    }

    @Test public void veryLargeCostsDoNotOverflowOrLosePrecision() {
        MedicalService huge = new Operation(900, "Experimental surgery", "1000000000.00", Operation.Complexity.HIGH);
        TreatmentCourse c = d.system.createTreatmentCourse(d.alice, d.drSmith, CourseType.STANDARD);
        c.addService(huge);
        TreatmentEstimate e = d.system.estimateTreatmentCost(c);
        assertEquals(Money.of("2500000000.00"), c.calculateTotalCost());
        assertEquals(Money.of("2750000000.00"), e.getEstimatedAmount());     // +10% surcharge
        assertEquals(Money.of("550000000.00"), e.getClientPays());           // client pays the 20% not covered
    }

    @Test public void smallestPossibleCostIsKept() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(new CheckUp(901, "tiny", "0.01"));
        assertEquals(Money.of("0.01"), c.calculateTotalCost());
    }

    @Test public void roundingIsHalfUpToTwoDecimals() {
        assertEquals(new BigDecimal("2.68"), Money.round(new BigDecimal("2.675")));
        assertEquals(new BigDecimal("2.67"), Money.round(new BigDecimal("2.674")));
    }

    @Test public void violationMessagesNameTheKindAndTheRule() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        try {
            c.restart();
            fail("restart of a PLANNED course must be refused");
        } catch (OclViolationException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("PRE violated [BR09]"));
        }
    }

    @Test public void everyForcedErrorProducesANonEmptyMessageWithItsRuleId() {
        final TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        Map<String, Code> forced = new LinkedHashMap<String, Code>();
        forced.put("BR02", c::activate);
        forced.put("BR08", () -> { c.cancel(); c.cancel(); });
        forced.put("BR10", () -> c.recordCompletion(BigDecimal.ONE, LocalDate.now()));
        forced.put("BR13", () -> new InsurancePolicy("P", "X", "101", "0"));
        forced.put("BR14", () -> new Notification(1, null, "x"));
        forced.put("BR16", () -> new SpecialistTreatmentRequest(1, null, "x"));
        forced.put("BR17", () -> new Practitioner(-1, "Dr Z", "x", "GP"));
        forced.put("BR18", () -> new Client(5, "Future", "x", LocalDate.now().plusYears(1)));
        forced.put("BR19", () -> new CheckUp(1, "neg", "-1"));
        forced.put("BR22", () -> d.system.cancelTreatmentCourse(c, d.drJones));
        for (Map.Entry<String, Code> en : forced.entrySet()) {
            try {
                en.getValue().run();
                fail("no violation for " + en.getKey());
            } catch (OclViolationException e) {
                assertEquals(en.getKey(), e.getRuleId());
                assertTrue(e.getMessage().contains(en.getKey()) && e.getMessage().length() > 25);
            } catch (Exception other) {
                fail("unexpected exception for " + en.getKey() + ": " + other);
            }
        }
    }

    @Test(timeout = 5000) public void volumeTestFiveThousandCoursesWithServicesAndEstimates() {   //Volume test: 5000 courses must be handled inside 5 seconds 
        for (int i = 0; i < 5000; i++) {
            TreatmentCourse c = d.system.createTreatmentCourse(i % 2 == 0 ? d.alice : d.bob, d.drSmith,
                    i % 3 == 0 ? CourseType.LONG_TERM : CourseType.STANDARD);
            d.system.selectMedicalServices(c, Arrays.asList(d.consult, d.checkup));
            d.system.recordEstimateAgreement(d.system.estimateTreatmentCost(c), true);
        }
        assertEquals(5000, d.system.listTreatmentCourses().size());
        assertEquals(2500, d.alice.getCourses().size());
    }
}
