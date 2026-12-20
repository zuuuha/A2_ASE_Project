package lhm.model;

import lhm.ocl.Ocl;
import java.time.LocalDate;

public class SpecialistTreatmentRequest {

    private final int requestId;
    private final LocalDate requestDate;
    private final String requestDetails;
    private String requestStatus = "NEW";
    private final ExternalHospital hospital;

    public SpecialistTreatmentRequest(int requestId, ExternalHospital hospital, String requestDetails) {
        // context SpecialistTreatmentRequest inv BR16: self.hospital->size() = 1 and self.requestDetails <> ''
        Ocl.inv(hospital != null && requestDetails != null && !requestDetails.trim().isEmpty(), "BR16",
                "a request needs a hospital and details");
        this.requestId = requestId;
        this.hospital = hospital;
        this.requestDetails = requestDetails;
        this.requestDate = LocalDate.now();
    }

    public void recordRequest() {
        requestStatus = "RECEIVED";
    }

    public int getRequestId() {
        return requestId;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public String getRequestDetails() {
        return requestDetails;
    }

    public String getRequestStatus() {
        return requestStatus;
    }

    public ExternalHospital getHospital() {
        return hospital;
    }
}
