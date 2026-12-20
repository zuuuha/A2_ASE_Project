package lhm.app;

import lhm.model.*;
import lhm.ocl.OclViolationException;
import lhm.system.LHMSystem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;

public class Main {

    public static void main(String[] args) {

        SeedData data = new SeedData();
        LHMSystem system = data.system;

        // 1. patient medical information
        System.out.println("\n1. Patient Medical Information");

        MedicalRecord record = system.retrieveMedicalHistory(data.alice);

        System.out.println("Medical history: " + record.retrieveHistory());
        System.out.println("Allergies: " + record.analyseAllergies());

        // 2. create a standard treatment course
        System.out.println("\n2. Create Treatment Course");

        TreatmentCourse course = system.createTreatmentCourse(
                data.alice, data.drSmith, CourseType.STANDARD);

        system.selectMedicalServices(
                course, Arrays.asList(data.consult, data.surgery, data.flu));

        System.out.print(course.arrangeTreatment());

        BigDecimal servicesTotal = course.calculateTotalCost();

        System.out.println("Services subtotal: " + servicesTotal);

        // 3. calculate treatment estimate
        System.out.println("\n3. Treatment Cost Estimate");

        TreatmentEstimate estimate = system.estimateTreatmentCost(course);

        System.out.println("Services subtotal: " + servicesTotal);
        BigDecimal surcharge = estimate.getEstimatedAmount().subtract(servicesTotal);

        System.out.println("+ Insurance surcharge (10%): " + surcharge);
        System.out.println("Estimated treatment cost: "
                + estimate.getEstimatedAmount());

        System.out.println("Insurance covers (80%): "
                + estimate.getInsuranceCovered());

        System.out.println("Client pays (20%): "
                + estimate.getClientPays());

        // 4. client Agreement
        System.out.println("\n4. Client Agreement");

        system.recordEstimateAgreement(estimate, true);

        System.out.println("Client accepted the estimated treatment cost: "
                + estimate.getEstimatedAmount());

        // 5. cancel and restart the same course
        System.out.println("\n5. Cancel and Restart Course");

        system.cancelTreatmentCourse(course, data.alice);

        System.out.println("Course ID: " + course.getCourseId());
        System.out.println("Status after cancellation: " + course.getStatus());

        BigDecimal restartFee = system.restartTreatmentCourse(course);

        System.out.println("Restart fee: " + restartFee);
        System.out.println("Status after restart: " + course.getStatus());

        // 6. record treatment completion
        System.out.println("\n6. Treatment Completion");

        BigDecimal finalCost = estimate.getEstimatedAmount().add(restartFee);

        System.out.println("Estimated treatment cost: "
                + estimate.getEstimatedAmount());

        System.out.println("Restart fee: " + restartFee);
        System.out.println("Final treatment cost: " + finalCost);

        system.recordTreatmentCompletion(
                course, finalCost, LocalDate.now());

        System.out.println("Final course status: " + course.getStatus());
        System.out.println("Completion date: " + course.getActualCompletionDate());

        // 7. long-term treatment course
        System.out.println("\n7. Long-Term Treatment Course");

        TreatmentCourse longTermCourse = system.createTreatmentCourse(
                data.bob, data.drPatel, CourseType.LONG_TERM);

        system.selectMedicalServices(
                longTermCourse, Arrays.asList(data.checkup));

        TreatmentEstimate longTermEstimate
                = system.estimateTreatmentCost(longTermCourse);

        system.recordEstimateAgreement(longTermEstimate, true);

        System.out.println("Course ID: " + longTermCourse.getCourseId());
        System.out.println("Total cost for 3 months: "
                + longTermCourse.calculateTotalCost());

        system.updateTreatmentCourse(longTermCourse, 6, data.drPatel);

        System.out.println("Total cost after extending to 6 months: "
                + longTermCourse.calculateTotalCost());

        // 8. specialist referral
        System.out.println("\n8. Specialist Hospital Referral");

        SpecialistTreatmentRequest request
                = system.receiveSpecialistTreatmentRequest(
                        new SpecialistTreatmentRequest(
                                1, data.stMarys,
                                "Needs specialist knee consultation"));

        SpecialistReferralCourse referralCourse
                = system.createSpecialistCourse(
                        request, data.bob, data.drPatel);

        system.selectMedicalServices(
                referralCourse, Arrays.asList(data.consult));

        System.out.println("Referral course ID: "
                + referralCourse.getCourseId());

        System.out.println("Referral treatment cost (including 20% provider charge): "
                + referralCourse.calculateTotalCost());

        // 9. OCL Constraint Checks
        System.out.println("\n9. OCL Constraint Checks");

        TreatmentCourse secondCourse = system.createTreatmentCourse(
                data.alice, data.drSmith, CourseType.STANDARD);

        System.out.println("Created an OCL test course for Alice. Course ID: "
                + secondCourse.getCourseId());

        System.out.println("Checking cancellation of a completed course:");
        try {
            course.cancel();
        } catch (OclViolationException e) {
            System.out.println("Constraint violation: " + e.getMessage());
        }

        System.out.println("Checking the patient's penicillin allergy:");
        try {
            secondCourse.addService(data.penicillinShot);
        } catch (OclViolationException e) {
            System.out.println("Constraint violation: " + e.getMessage());
        }

        System.out.println("Checking unauthorised course cancellation:");
        try {
            system.cancelTreatmentCourse(secondCourse, data.drJones);
        } catch (OclViolationException e) {
            System.out.println("Constraint violation: " + e.getMessage());
        }

        // 10. system summary
        System.out.println("\n10. System Summary");
        System.out.println("All registered courses (including the OCL test course):");

        for (TreatmentCourse registeredCourse : system.listTreatmentCourses()) {
            System.out.println(registeredCourse.getCourseDetails());
        }

        System.out.println("Notifications created: "
                + system.getNotifications().size());

        // display the number of active treatment courses for each registered client
        for (Client client : system.getClients()) {
            System.out.println("Active courses for " + client.getName()
                    + ": " + client.activeCourses().size());
        }
    }
}
