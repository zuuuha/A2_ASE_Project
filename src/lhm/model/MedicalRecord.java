package lhm.model;

import java.time.LocalDate;
import java.util.*;

public class MedicalRecord {

    private final int recordId;
    private LocalDate lastUpdated;
    private final List<String> history = new ArrayList<>();
    private final Set<String> allergies = new LinkedHashSet<>();

    public MedicalRecord(int recordId) {
        this.recordId = recordId;
        this.lastUpdated = LocalDate.now();
    }

    public void addHistoryEntry(String entry) {
        history.add(entry);
        lastUpdated = LocalDate.now();
    }

    public void addAllergy(String allergy) {
        allergies.add(allergy.toLowerCase());
        lastUpdated = LocalDate.now();
    }

    public List<String> retrieveHistory() {
        return Collections.unmodifiableList(history);
    }

    public List<String> analyseAllergies() {
        return Collections.unmodifiableList(new ArrayList<String>(allergies));
    }

    public boolean isAllergicTo(String substance) {
        return allergies.contains(substance.toLowerCase());
    }

    public int getRecordId() {
        return recordId;
    }

    public LocalDate getLastUpdated() {
        return lastUpdated;
    }
}
