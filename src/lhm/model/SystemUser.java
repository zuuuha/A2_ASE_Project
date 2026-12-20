package lhm.model;

import lhm.ocl.Ocl;


public abstract class SystemUser {
    private final int userId;
    private final String name;
    private final String contactDetails;

    protected SystemUser(int userId, String name, String contactDetails) {
        // context SystemUser inv BR17: self.name <> '' and self.userId > 0
        Ocl.inv(name != null && !name.trim().isEmpty() && userId > 0, "BR17", "user needs a positive id and a non-empty name");
        this.userId = userId;
        this.name = name;
        this.contactDetails = contactDetails;
    }

    public int getUserId()            { return userId; }
    public String getName()           { return name; }
    public String getContactDetails() { return contactDetails; }
}
