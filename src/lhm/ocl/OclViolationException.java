package lhm.ocl;

public class OclViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Kind {
        INV, PRE, POST
    }

    private final Kind kind;
    private final String ruleId;

    public OclViolationException(Kind kind, String ruleId, String message) {
        super(kind + " violated [" + ruleId + "]: " + message);
        this.kind = kind;
        this.ruleId = ruleId;
    }

    public Kind getKind() {
        return kind;
    }

    public String getRuleId() {
        return ruleId;
    }
}
