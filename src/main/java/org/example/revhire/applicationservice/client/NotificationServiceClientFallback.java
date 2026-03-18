package org.example.revhire.applicationservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class NotificationServiceClientFallback implements NotificationServiceClient {

    @Override
    public void sendNotification(Map<String, Object> notificationPayload) {
        log.warn("Notification service unavailable. Could not send notification: {}", notificationPayload);
    }
}
