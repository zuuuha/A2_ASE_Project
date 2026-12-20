package lhm.model;

import java.math.BigDecimal;


public class Operation extends BaseMedicalService {
    public enum Complexity {
        LOW("1.0"), MEDIUM("1.5"), HIGH("2.5"); // complexity low 1.0, medium 1.5, high 2.5)
        private final BigDecimal factor;
        Complexity(String f) { this.factor = new BigDecimal(f); }
        public BigDecimal factor() { return factor; }
    }

    private final Complexity complexityLevel;

    public Operation(int id, String name, String baseCost, Complexity complexityLevel) {
        super(id, name, baseCost);
        this.complexityLevel = complexityLevel;
    }

    @Override 
    public BigDecimal calculateCost(){ 
        return Money.round(
                getBaseCost().multiply(complexityLevel.factor())
        ); 
    }
    
    
    @Override public String getServiceDescription() { return "Operation: " + getName() + " (" + complexityLevel + " complexity)"; }
}
