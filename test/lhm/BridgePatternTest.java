package lhm;

import lhm.app.SeedData;
import lhm.model.*;
import org.junit.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.Assert.*;

public class BridgePatternTest {

    private SeedData d;

    @Before
    public void setUp() {
        d = new SeedData();
    }

    @Test
    public void sameServiceCanBeUsedByEveryCourseType() {
        TreatmentCourse std = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        TreatmentCourse lt = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.LONG_TERM);
        std.addService(d.checkup);
        lt.addService(d.checkup);
        assertSame(std.getServices().get(0), lt.getServices().get(0));
    }

    @Test
    public void anyCourseCanHoldAnyMixOfServices() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        d.system.selectMedicalServices(c, Arrays.asList(d.surgery, d.flu, d.consult, d.checkup));
        assertEquals(4, c.getServices().size());
    }

    @Test
    public void refinedAbstractionsCombineTheSameServicesDifferently() {
        TreatmentCourse std = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        TreatmentCourse lt = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.LONG_TERM);
        std.addService(d.consult);
        lt.addService(d.consult);
        assertEquals(Money.of("150.00"), std.calculateTotalCost());
        assertEquals(Money.of("225.00"), lt.calculateTotalCost());   // 150 + 3 months x 25
    }

    @Test
    public void concreteImplementorsPriceThemselves() {
        assertEquals(Money.of("2500.00"), d.surgery.calculateCost());   // 1000 x 2.5
        assertEquals(Money.of("40.00"), d.flu.calculateCost());       // 30 + 10
        assertEquals(Money.of("150.00"), d.consult.calculateCost());
        assertEquals(Money.of("80.00"), d.checkup.calculateCost());
    }

    @Test
    public void arrangeTreatmentDelegatesToEachService() {
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(d.surgery);
        c.addService(d.flu);
        String text = c.arrangeTreatment();
        assertTrue(text.contains("Operation: Knee surgery"));
        assertTrue(text.contains("Vaccination: Flu vaccine"));
    }

    @Test
    public void newServiceTypeNeedsNoChangeToTheAbstraction() {
        MedicalService physio = new MedicalService() {       //new implementor
            public BigDecimal calculateCost() {
                return Money.of("60.00");
            }

            public String getServiceDescription() {
                return "Physio session";
            }

            public String getName() {
                return "Physio";
            }
        };
        TreatmentCourse c = d.system.createTreatmentCourse(d.bob, d.drSmith, CourseType.STANDARD);
        c.addService(physio);
        assertEquals(Money.of("60.00"), c.calculateTotalCost());
    }
}
