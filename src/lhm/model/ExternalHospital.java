package lhm.model;

public class ExternalHospital {

    private final int hospitalId;
    private final String hospitalName;
    private final String contactDetails;

    public ExternalHospital(int hospitalId, String hospitalName, String contactDetails) {
        this.hospitalId = hospitalId;
        this.hospitalName = hospitalName;
        this.contactDetails = contactDetails;
    }

    public int getHospitalId() {
        return hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getContactDetails() {
        return contactDetails;
    }
}
