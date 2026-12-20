package lhm;

import lhm.ocl.OclViolationException;
import static org.junit.Assert.*;

public final class TestSupport {
    private TestSupport() { }


    public interface Code { void run() throws Exception; }

    
    public static void assertViolation(OclViolationException.Kind kind, String ruleId, Code code) {
        try {
            code.run();
        } catch (OclViolationException e) {
            assertEquals("wrong rule id: " + e.getMessage(), ruleId, e.getRuleId());
            assertEquals("wrong kind of violation: " + e.getMessage(), kind, e.getKind());
            return;                                    // the expected violation happened, test passes
        } catch (Exception other) {
            fail("expected an OCL violation of " + ruleId + " but got " + other);
        }
        fail("expected an OCL violation of " + ruleId + " but nothing was thrown");
    }


    public static void expectThrows(Class<? extends Throwable> type, Code code) {
        try {
            code.run();
        } catch (Throwable t) {
            assertTrue("expected " + type.getSimpleName() + " but got " + t, type.isInstance(t));
            return;
        }
        fail("expected " + type.getSimpleName() + " but nothing was thrown");
    }

 
    public static void expectNoThrow(Code code) {
        try {
            code.run();
        } catch (Throwable t) {
            fail("did not expect an exception but got " + t);
        }
    }
}
