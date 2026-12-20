package lhm.app;

import lhm.model.*;
import lhm.system.LHMSystem;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;


public final class SeedData {
    public final LHMSystem system = new LHMSystem();
    public final Client alice, bob;
    public final Practitioner drSmith, drPatel, drJones;
    public final ExternalHospital stMarys;
    public final MedicalService surgery, flu, consult, checkup, penicillinShot;

    public SeedData() {
        alice = new Client(1, "Alice Brown", "alice@mail.com", LocalDate.of(1990, 5, 12));
        bob   = new Client(2, "Bob Green",   "bob@mail.com",   LocalDate.of(1975, 11, 3));
        alice.setInsurancePolicy(new InsurancePolicy("POL-100", "AXA Health", "10", "80"));   // 10% surcharge, 80% cover
        alice.getMedicalRecord().addHistoryEntry("2022: appendix removal");
        alice.getMedicalRecord().addAllergy("Penicillin");
        bob.getMedicalRecord().addHistoryEntry("2023: knee injury");

        drSmith = new Practitioner(10, "Dr Smith", "smith@lhm.uk", "Surgeon");
        drPatel = new Practitioner(11, "Dr Patel", "patel@lhm.uk", "Consultant");
        drJones = new Practitioner(12, "Dr Jones", "jones@lhm.uk", "Anaesthetist");

        stMarys = new ExternalHospital(1, "St Mary's Hospital", "referrals@stmarys.nhs");

        surgery        = new Operation(100, "Knee surgery", "1000.00", Operation.Complexity.HIGH); 
        flu            = new Vaccination(101, "Flu vaccine", "30.00", "10.00");                      
        consult        = new Consultation(102, "Specialist consultation", "150.00");
        checkup        = new CheckUp(103, "Annual check-up", "80.00");
        penicillinShot = new Vaccination(104, "Penicillin", "20.00", "5.00");

        system.registerClient(alice);   system.registerClient(bob);
        system.registerPractitioner(drSmith); system.registerPractitioner(drPatel); system.registerPractitioner(drJones);
    }

    public List<MedicalService> basicServices() { return Arrays.asList(consult, checkup, flu); }
}
