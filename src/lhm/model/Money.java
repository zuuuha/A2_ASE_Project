package lhm.model;

import java.math.BigDecimal;
import java.math.RoundingMode;


public final class Money {

    public static final BigDecimal ZERO = new BigDecimal("0.00");

    private Money() {
    }

    public static BigDecimal of(String value) {
        return round(new BigDecimal(value));
    }

    public static BigDecimal round(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentOf(BigDecimal base, BigDecimal percent) {
        return round(base.multiply(percent).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
    }
}
