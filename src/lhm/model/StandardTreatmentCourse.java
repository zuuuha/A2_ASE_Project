package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;
import java.time.LocalDate;

public class StandardTreatmentCourse extends TreatmentCourse {

    public StandardTreatmentCourse(int id, Client c, Practitioner p, LocalDate start) {
        super(id, c, p, start, 0);
    }

    @Override
    public BigDecimal calculateTotalCost() {
        BigDecimal result = sumOfServices();
        BigDecimal viaCollect = Money.ZERO;
        for (MedicalService s : getServices()) {
            viaCollect = viaCollect.add(s.calculateCost());
        }
        Ocl.post(result.compareTo(Money.round(viaCollect)) == 0, "BR23", "iterate and collect->sum must agree");
        return result;
    }

    @Override
    public boolean isLongTerm() {
        return false;
    }
}
