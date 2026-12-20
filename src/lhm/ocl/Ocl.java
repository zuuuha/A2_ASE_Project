package lhm.ocl;

import lhm.ocl.OclViolationException.Kind;

public final class Ocl {

    private Ocl() {
    }

    public static void inv(boolean condition, String ruleId, String text) {
        if (!condition) {
            throw new OclViolationException(Kind.INV, ruleId, text);
        }
    }

    public static void pre(boolean condition, String ruleId, String text) {
        if (!condition) {
            throw new OclViolationException(Kind.PRE, ruleId, text);
        }
    }

    public static void post(boolean condition, String ruleId, String text) {
        if (!condition) {
            throw new OclViolationException(Kind.POST, ruleId, text);
        }
    }
}
