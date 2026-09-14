package kz.bay.parfume.shared.notification;

/** Outbound notification contract. Delivery is best effort, as in the Telegram adapter. */
public interface NotificationGateway {
    void notifyAdmins(String message);

    void notifyUser(String recipientId, String message);
}
