package lhm.model;

import lhm.ocl.Ocl;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public abstract class TreatmentCourse {

    public static final BigDecimal RESTART_FEE = Money.of("50.00"); //restart fee set to 50 (assumption)

    private final int courseId;
    private final LocalDate startDate;
    private CourseStatus status = CourseStatus.PLANNED;
    private final Client client;                                   // 1
    private final Practitioner contactPractitioner;                // 1
    private final List<Practitioner> additionalPractitioners = new ArrayList<>(); // 0..*
    private final List<MedicalService> services = new ArrayList<>(); // the bridge: 1..* once active
    private final List<TreatmentEstimate> estimates = new ArrayList<>();
    private int estimatedDuration;                                 // months
    private LocalDate expectedCompletionDate;
    private LocalDate actualCompletionDate;
    private BigDecimal finalCost = Money.ZERO;
    private BigDecimal restartFee = Money.ZERO;

    
    protected TreatmentCourse(int courseId, Client client, Practitioner contact, 
            LocalDate startDate, int estimatedDuration) {
        Ocl.inv(client != null && contact != null && startDate != null, 
                "BR01", 
                "a course needs one client, one contact practitioner and a start date");
        
        
        Ocl.inv(estimatedDuration >= 0, "BR07", "duration cannot be negative");
        this.courseId = courseId;
        this.client = client;
        this.contactPractitioner = contact;
        this.startDate = startDate;
        this.estimatedDuration = estimatedDuration;
        this.expectedCompletionDate = startDate.plusMonths(estimatedDuration);
        // context TreatmentCourse inv BR25: self.isLongTerm() = self.oclIsTypeOf(LongTermTreatmentCourse)
        Ocl.inv(isLongTerm() == (this instanceof LongTermTreatmentCourse), "BR25",
                "isLongTerm() must be true exactly for a LongTermTreatmentCourse");
        client.addCourse(this);
        contact.addCourse(this);
    }


    // bridge operations and ocl rules for adding a service
    public void addService(MedicalService service) {
        Ocl.pre(service != null, "BR03", "service must not be null");
        Ocl.pre(canBeModified(), "BR03", "services can only be added to a PLANNED or ACTIVE course");
        Ocl.pre(!client.getMedicalRecord().isAllergicTo(service.getName()), "BR04",
                "client is allergic to " + service.getName());
        int before = services.size();
        services.add(service);
        Ocl.post(services.contains(service) && services.size() == before + 1, "BR03", "service was not added");
    }

    
    public void removeService(MedicalService service) {
        Ocl.pre(canBeModified(), "BR20",
                "cancelled or completed courses cannot be modified");
        Ocl.pre(services.contains(service), "BR20",
                "service is not part of this course");
        Ocl.pre(status == CourseStatus.PLANNED || services.size() > 1, "BR20",
                "an ACTIVE course must keep at least one service");

        int before = services.size();
        services.remove(service);

        Ocl.post(!services.contains(service) && services.size() == before - 1,
                "BR20", "service was not removed");
    }


    public String arrangeTreatment() {
        StringBuilder sb = new StringBuilder();
        for (MedicalService s : services) {
            sb.append("- ").append(s.getServiceDescription()).append('\n');
        }
        return sb.toString();
    }

    //each course type calculates its total cost in its own way (abstraction)
    public abstract BigDecimal calculateTotalCost();

    public abstract boolean isLongTerm();

    // context MedicalService::calculateCost() : Decimal
    //   post BR26: result >= 0           (contract of the MedicalService interface; checked here by the caller)
    // OCL view of the loop:  self.services->iterate(s : MedicalService; acc : Decimal = 0 | acc + s.calculateCost())
    protected BigDecimal sumOfServices() {
        BigDecimal total = Money.ZERO;

        for (MedicalService s : services) {
            BigDecimal cost = s.calculateCost();
            Ocl.post(cost != null && cost.signum() >= 0, "BR26", s.getName() + " returned a negative or missing cost");
            total = total.add(cost);
        }
        return Money.round(total);
    }

    public void activate() {
        Ocl.pre(status == CourseStatus.PLANNED && !services.isEmpty(), "BR02", 
                "only a PLANNED course with services can start");
        status = CourseStatus.ACTIVE;
        
        Ocl.post(status == CourseStatus.ACTIVE, "BR02", 
                "course should be ACTIVE");
    }

    // context TreatmentCourse::updateDetails(newDuration : Integer) : Boolean
    //   pre BR07: self.isLongTerm and newDuration > 0 and self.canBeModified()
    //   post BR07: self.estimatedDuration = newDuration
    public boolean updateDetails(int newDuration) {
        Ocl.pre(isLongTerm(), "BR07", "only long-term courses can change duration");
        Ocl.pre(newDuration > 0, "BR07", "new duration must be positive");
        Ocl.pre(canBeModified(), "BR07", "cancelled or completed courses cannot be edited");
        estimatedDuration = newDuration;
        expectedCompletionDate = startDate.plusMonths(newDuration);
        Ocl.post(estimatedDuration == newDuration, "BR07", "duration not updated");
        return true;
    }

    // context TreatmentCourse::cancel() : Boolean
    //   pre BR08: self.status = PLANNED or self.status = ACTIVE
    //   post BR08: self.status = CANCELLED
    public boolean cancel() {
        Ocl.pre(canBeModified(), "BR08", "only PLANNED or ACTIVE courses can be cancelled");
        status = CourseStatus.CANCELLED;
        Ocl.post(status == CourseStatus.CANCELLED, "BR08", "course should be CANCELLED");
        return true;
    }

    // context TreatmentCourse::restart() : Decimal
    //   pre BR09: self.status = CANCELLED
    //   post BR09: self.status = ACTIVE and self.restartFee > 0 and result = self.restartFee
    public BigDecimal restart() {
        Ocl.pre(status == CourseStatus.CANCELLED, "BR09", "only a CANCELLED course can be restarted");
        Ocl.pre(!services.isEmpty(), "BR09", "course has no services to restart");
        status = CourseStatus.ACTIVE;
        restartFee = RESTART_FEE;
        Ocl.post(status == CourseStatus.ACTIVE && restartFee.signum() > 0, "BR09", "restart must charge a fee");
        return restartFee;
    }

    // context TreatmentCourse::recordCompletion(cost : Decimal, date : Date)
    //   pre BR10: self.status = ACTIVE and cost >= 0 and date >= self.startDate
    //   post BR10: self.status = COMPLETED and self.finalCost = cost and self.actualCompletionDate = date
    
    public void recordCompletion(BigDecimal cost, LocalDate date) {
        Ocl.pre(status == CourseStatus.ACTIVE, "BR10", "only an ACTIVE course can be completed");
        Ocl.pre(cost != null && cost.signum() >= 0, "BR10", "final cost cannot be negative");
        Ocl.pre(date != null && !date.isBefore(startDate), "BR10", "completion date cannot be before the start date");
        finalCost = Money.round(cost);
        actualCompletionDate = date;
        status = CourseStatus.COMPLETED;
        Ocl.post(status == CourseStatus.COMPLETED && finalCost.compareTo(Money.round(cost)) == 0
                && actualCompletionDate.equals(date), "BR10", "completion was not recorded");
    }

    public boolean canBeModified() {
        return status == CourseStatus.PLANNED || status == CourseStatus.ACTIVE;
    }

    // context TreatmentCourse::isAuthorisedToModify(actor : SystemUser) : Boolean
    //   post BR22: result = (self.client = actor or self.contactPractitioner = actor
    //                        or self.additionalPractitioners->includes(actor))
    
    public boolean isAuthorisedToModify(SystemUser actor) {
        return actor != null && (actor == client || actor == contactPractitioner || additionalPractitioners.contains(actor));
    } // the client of the course and the practitioners involved in it may update or cancel it.

    // context TreatmentCourse::addAdditionalPractitioner(p : Practitioner)
    //   pre BR12: p <> self.contactPractitioner and not self.additionalPractitioners->includes(p)
    public void addAdditionalPractitioner(Practitioner p) {
        Ocl.pre(p != null && p != contactPractitioner && !additionalPractitioners.contains(p), "BR12",
                "practitioner must be new and different from the contact practitioner");
        additionalPractitioners.add(p);
        p.addCourse(this);
    }

    public void addEstimate(TreatmentEstimate e) {
        estimates.add(e);
    }

    public String getCourseDetails() {
        return "Course " + courseId + " [" + status + "] client=" + client.getName()
                + ", contact=" + contactPractitioner.getName() + ", services=" + services.size()
                + ", total=" + calculateTotalCost();
    }

    public int getCourseId() {
        return courseId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public Client getClient() {
        return client;
    }

    public Practitioner getContactPractitioner() {
        return contactPractitioner;
    }

    public List<Practitioner> getAdditionalPractitioners() {
        return Collections.unmodifiableList(additionalPractitioners);
    }

    public List<MedicalService> getServices() {
        return Collections.unmodifiableList(services);
    }

    public List<TreatmentEstimate> getEstimates() {
        return Collections.unmodifiableList(estimates);
    }

    public int getEstimatedDuration() {
        return estimatedDuration;
    }

    public LocalDate getExpectedCompletionDate() {
        return expectedCompletionDate;
    }

    public LocalDate getActualCompletionDate() {
        return actualCompletionDate;
    }

    public BigDecimal getFinalCost() {
        return finalCost;
    }

    public BigDecimal getRestartFee() {
        return restartFee;
    }
}
