package lhm.model;

import lhm.ocl.Ocl;
import java.time.LocalDate;


public class Notification {
    private final int notificationId;
    private final SystemUser recipient;
    private final String message;
    private LocalDate sentDate;
    private String notificationStatus = "PENDING";

    public Notification(int notificationId, SystemUser recipient, String message) {
        // context Notification inv BR14: self.recipient->size() = 1 and self.message <> ''
        Ocl.inv(recipient != null && message != null && !message.trim().isEmpty(), "BR14", "notification needs a recipient and a message");
        this.notificationId = notificationId;
        this.recipient = recipient;
        this.message = message;
    }

    public void send() { sentDate = LocalDate.now(); notificationStatus = "SENT"; }

    public int getNotificationId()          { return notificationId; }
    public SystemUser getRecipient()        { return recipient; }
    public String getMessage()              { return message; }
    public LocalDate getSentDate()          { return sentDate; }
    public String getNotificationStatus()   { return notificationStatus; }
}
