package com.example.supervisionlivraisons.models;

public class AdminNotificationStatus {
    private boolean hasNewMessagesNotification;
    private int unreadMessagesCount;
    private boolean hasNewRetoursNotification;
    private int totalNewRetoursCount;

    public boolean isHasNewMessagesNotification() {
        return hasNewMessagesNotification;
    }

    public int getUnreadMessagesCount() {
        return Math.max(unreadMessagesCount, 0);
    }

    public boolean isHasNewRetoursNotification() {
        return hasNewRetoursNotification;
    }

    public int getTotalNewRetoursCount() {
        return Math.max(totalNewRetoursCount, 0);
    }

    public int getGlobalBadgeCount() {
        return getUnreadMessagesCount() + getTotalNewRetoursCount();
    }
}
