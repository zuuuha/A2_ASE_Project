package lhm.model;

import lhm.ocl.Ocl;
import java.time.LocalDate;
import java.util.*;

public class Client extends SystemUser {

    private final LocalDate dateOfBirth;
    private final MedicalRecord medicalRecord;          // multiplicity 1
    private InsurancePolicy insurancePolicy;            // multiplicity 0..1
    private final List<TreatmentCourse> courses = new ArrayList<>(); // 0..*

    public Client(int userId, String name, String contactDetails, LocalDate dateOfBirth) {
        super(userId, name, contactDetails);
        // context Client inv BR18: self.dateOfBirth <= Date::today()
        Ocl.inv(dateOfBirth != null && !dateOfBirth.isAfter(LocalDate.now()), "BR18", "date of birth cannot be in the future");
        this.dateOfBirth = dateOfBirth;
        this.medicalRecord = new MedicalRecord(userId);
    }

    public void setInsurancePolicy(InsurancePolicy policy) {
        this.insurancePolicy = policy;
    }

    public void addCourse(TreatmentCourse course) {
        courses.add(course);
    }

    // context Client::activeCourses() : Sequence(TreatmentCourse)
    //   post BR24: result = self.courses->select(c | c.status = CourseStatus::ACTIVE)
    //              and result->forAll(c | c.status = CourseStatus::ACTIVE)
    public List<TreatmentCourse> activeCourses() {
        List<TreatmentCourse> result = new ArrayList<TreatmentCourse>();
        for (TreatmentCourse c : courses) {                                  // select(...)
            if (c.getStatus() == CourseStatus.ACTIVE) {
                result.add(c);
            }
        }
        boolean allActive = true;                                            // forAll(...)
        for (TreatmentCourse c : result) {
            allActive = allActive && c.getStatus() == CourseStatus.ACTIVE;
        }
        Ocl.post(allActive, "BR24", "result must contain only ACTIVE courses");
        return result;
    }

    public MedicalRecord getMedicalRecord() {
        return medicalRecord;
    }

    public InsurancePolicy getInsurancePolicy() {
        return insurancePolicy;
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }
}
