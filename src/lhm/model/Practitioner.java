package lhm.model;

import java.util.*;

public class Practitioner extends SystemUser {

    private final String speciality;
    private final List<TreatmentCourse> courses = new ArrayList<>();

    public Practitioner(int userId, String name, String contactDetails, String speciality) {
        super(userId, name, contactDetails);
        this.speciality = speciality;
    }

    public void addCourse(TreatmentCourse c) {
        courses.add(c);
    }

    public String getSpeciality() {
        return speciality;
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(courses);
    }
}
