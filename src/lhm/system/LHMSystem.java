package lhm.system;

import lhm.model.*;
import lhm.ocl.Ocl;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class LHMSystem {

    private final List<Client> clients = new ArrayList<>();
    private final List<Practitioner> practitioners = new ArrayList<>();
    private final List<TreatmentCourse> courses = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final List<SpecialistTreatmentRequest> requests = new ArrayList<>();
    private int nextCourseId = 1000, nextEstimateId = 5000, nextNotificationId = 9000;

    // context LHMSystem::registerClient(c : Client)
    //   pre  BR15: not c.oclIsUndefined() and not self.clients->includes(c)
    //   post BR15: self.clients->includes(c) and self.clients->size() = self.clients@pre->size() + 1
    /*public void registerClient(Client c) {
        clients.add(c);
    }*/ //commented to fix failed tests
    
    public void registerClient(Client c) {
        Ocl.pre(c != null && !clients.contains(c), "BR15",
                "client must be valid and must not already be registered");
        int before = clients.size();
        clients.add(c);
        Ocl.post(clients.contains(c) && clients.size() == before + 1,
                "BR15", "client was not registered correctly");
    } // to fix failed test D07

    // context LHMSystem::registerPractitioner(p : Practitioner)   (same contract as registerClient)
    /*public void registerPractitioner(Practitioner p) {
        practitioners.add(p);
    }*/ //commented this to fix failed test
    
    public void registerPractitioner(Practitioner p) {
        Ocl.pre(p != null && !practitioners.contains(p), "BR15",
                "practitioner must be valid and must not already be registered");
        int before = practitioners.size();
        practitioners.add(p);
        Ocl.post(practitioners.contains(p) && practitioners.size() == before + 1,
                "BR15", "practitioner was not registered correctly");
    }//to fix failed test D07

    // context LHMSystem::createTreatmentCourse(client : Client, contact : Practitioner, type : CourseType) : TreatmentCourse
    //   pre BR15: self.clients->includes(client) and self.practitioners->includes(contact)
    //   post BR15: result.status = PLANNED and client.courses->includes(result)
    //              and self.courses->size() = self.courses@pre->size() + 1
    public TreatmentCourse createTreatmentCourse(Client client, Practitioner contact, CourseType type) {
        //Ocl.pre(clients.contains(client) && practitioners.contains(contact), "BR15", "client and practitioner must be registered");
        Ocl.pre(client != null && contact != null && type != null
                && clients.contains(client) && practitioners.contains(contact),
                "BR15", "client, practitioner and course type must be valid and registered"); // to fix null-related check in D06 test

        int before = courses.size();
        TreatmentCourse course;
        if (type == CourseType.LONG_TERM) {
            course = new LongTermTreatmentCourse(nextCourseId++, client, contact, LocalDate.now(), 3);   // default 3 months
        } else {
            course = new StandardTreatmentCourse(nextCourseId++, client, contact, LocalDate.now());
        }
        courses.add(course);
        Ocl.post(course.getStatus() == CourseStatus.PLANNED && client.getCourses().contains(course)
                && courses.size() == before + 1, "BR15", "course was not created correctly");
        return course;
    }

    // context LHMSystem::retrieveMedicalHistory(client : Client) : MedicalRecord
    //   pre BR15: self.clients->includes(client)
    public MedicalRecord retrieveMedicalHistory(Client client) {
        Ocl.pre(clients.contains(client), "BR15", "client must be registered");
        return client.getMedicalRecord();
    }

    // context LHMSystem::selectMedicalServices(course, services : Sequence(MedicalService))
    //   pre BR03: services->notEmpty() and course.canBeModified()
    //   post BR03: services->forAll(s | course.services->includes(s))
    /*public void selectMedicalServices(TreatmentCourse course, List<MedicalService> services) {
        Ocl.pre(services != null && !services.isEmpty(), "BR03", "at least one service must be selected");
        for (MedicalService s : services) course.addService(s);       // loop in the sequence diagram
        Ocl.post(course.getServices().containsAll(services), "BR03", "not every service was added");
    }*/ //commented this section of code to fix the failed test D06
    
    public void selectMedicalServices(TreatmentCourse course, List<MedicalService> services) {
        Ocl.pre(course != null, "BR03", "a course must be given");
        Ocl.pre(services != null && !services.isEmpty(), "BR03", "at least one service must be selected");
        for (MedicalService s : services) {
            course.addService(s);
        }
        Ocl.post(course.getServices().containsAll(services), "BR03", "not every service was added");
    } // to fix failed test D06

    // context LHMSystem::estimateTreatmentCost(course : TreatmentCourse) : TreatmentEstimate
    //   pre BR05: course.services->notEmpty()
    public TreatmentEstimate estimateTreatmentCost(TreatmentCourse course) {
        return new TreatmentEstimate(nextEstimateId++, course);
    }

    public void recordEstimateAgreement(TreatmentEstimate estimate, boolean agreed) {
        Ocl.pre(estimate != null, "BR06", "an estimate must be given");

        TreatmentCourse course = estimate.getCourse();

        Ocl.pre(!estimate.hasResponse(), "BR06",
                "the client has already answered this estimate");
        Ocl.pre(course.getStatus() == CourseStatus.PLANNED, "BR06",
                "only a PLANNED course can be activated by an accepted estimate");

        estimate.recordAgreement(agreed);

        if (agreed) {
            course.activate();
            sendNotification(new Notification(nextNotificationId++, course.getClient(),
                    "Your treatment course " + course.getCourseId()
                    + " is confirmed. Estimated cost: " + estimate.getEstimatedAmount()));
            sendNotification(new Notification(nextNotificationId++, course.getContactPractitioner(),
                    "Client " + course.getClient().getName()
                    + " agreed to course " + course.getCourseId()));
        }

        Ocl.post(!agreed || course.getStatus() == CourseStatus.ACTIVE,
                "BR06", "agreed estimate must activate the course");
    }

    // context LHMSystem::updateTreatmentCourse(course : TreatmentCourse, newDuration : Integer, actor : SystemUser) : Boolean
    //   pre BR22: course.isAuthorisedToModify(actor)      (further pre/post-conditions: BR07)
    public boolean updateTreatmentCourse(TreatmentCourse course, int newDuration, SystemUser actor) {
        Ocl.pre(course != null, "BR07", "a course must be given");
        Ocl.pre(course.isAuthorisedToModify(actor), "BR22", "only the client or a practitioner of this course may change it");
        boolean ok = course.updateDetails(newDuration);
        notifyAllInvolved(course, "Course " + course.getCourseId() + " duration changed to " + newDuration + " months");
        return ok;
    }

    // context LHMSystem::cancelTreatmentCourse(course : TreatmentCourse, actor : SystemUser) : Boolean
    //   pre BR22: course.isAuthorisedToModify(actor)   
    public boolean cancelTreatmentCourse(TreatmentCourse course, SystemUser actor) {
        Ocl.pre(course != null, "BR08", "a course must be given");
        Ocl.pre(course.isAuthorisedToModify(actor), "BR22", "only the client or a practitioner of this course may cancel it");
        boolean ok = course.cancel();
        notifyAllInvolved(course, "Course " + course.getCourseId() + " was cancelled");
        return ok;
    }

    public BigDecimal restartTreatmentCourse(TreatmentCourse course) {
        BigDecimal fee = course.restart();
        notifyAllInvolved(course, "Course " + course.getCourseId() + " restarted. Restart fee: " + fee);
        return fee;
    }

    public void recordTreatmentCompletion(TreatmentCourse course, BigDecimal finalCost, LocalDate date) {
        course.recordCompletion(finalCost, date);
        notifyAllInvolved(course, "Course " + course.getCourseId() + " completed. Final cost: " + course.getFinalCost());
    }

    public SpecialistTreatmentRequest receiveSpecialistTreatmentRequest(SpecialistTreatmentRequest request) {
        Ocl.pre(request != null, "BR16", "request must not be null");
        request.recordRequest();
        requests.add(request);
        Ocl.post(request.getRequestStatus().equals("RECEIVED") && requests.contains(request), "BR16", "request not recorded");
        return request;
    }

    public SpecialistReferralCourse createSpecialistCourse(SpecialistTreatmentRequest request, Client client, Practitioner contact) {
        Ocl.pre(requests.contains(request), "BR16", "request has not been received yet");
        Ocl.pre(clients.contains(client) && practitioners.contains(contact), "BR15", "client and practitioner must be registered");
        SpecialistReferralCourse course = new SpecialistReferralCourse(nextCourseId++, client, contact, LocalDate.now(), request);
        courses.add(course);
        return course;
    }

    // context LHMSystem::sendNotification(n : Notification)
    //   pre BR14: not n.oclIsUndefined()      (the notification is only simulated: it is marked SENT and stored)
    public void sendNotification(Notification n) {
        Ocl.pre(n != null, "BR14", "a notification must be given");
        n.send();
        notifications.add(n);
    }

    // context LHMSystem::listTreatmentCourses() : Sequence(TreatmentCourse)
    //   post BR21: result->size() = self.courses->size() and result->includesAll(self.courses)
    public List<TreatmentCourse> listTreatmentCourses() {
        List<TreatmentCourse> result = Collections.unmodifiableList(new ArrayList<TreatmentCourse>(courses));
        Ocl.post(result.size() == courses.size() && result.containsAll(courses), "BR21", "list must contain every course");
        return result;
    }

    private void notifyAllInvolved(TreatmentCourse course, String message) {
        sendNotification(new Notification(nextNotificationId++, course.getClient(), message));
        sendNotification(new Notification(nextNotificationId++, course.getContactPractitioner(), message));
        for (Practitioner p : course.getAdditionalPractitioners()) {
            sendNotification(new Notification(nextNotificationId++, p, message));
        }
    }

    public List<Notification> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public List<Client> getClients() {
        return Collections.unmodifiableList(clients);
    }

    public List<Practitioner> getPractitioners() {
        return Collections.unmodifiableList(practitioners);
    }
}
