package lhm.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LongTermTreatmentCourse extends TreatmentCourse {

    public static final BigDecimal MONTHLY_FEE = Money.of("25.00");

    public LongTermTreatmentCourse(int id, Client c, Practitioner p, LocalDate start, int months) {
        super(id, c, p, start, months);
    }

    public boolean updateDuration(int newDuration) {
        return updateDetails(newDuration);
    }

    @Override
    public BigDecimal calculateTotalCost() {
        return Money.round(sumOfServices().add(MONTHLY_FEE.multiply(BigDecimal.valueOf(getEstimatedDuration()))));
    }

    @Override
    public boolean isLongTerm() {
        return true;
    }
}
