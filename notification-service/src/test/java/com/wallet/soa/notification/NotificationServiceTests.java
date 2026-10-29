package com.wallet.soa.notification;

import com.wallet.soa.notification.dto.NotificationRequest;
import com.wallet.soa.notification.dto.NotificationResponse;
import com.wallet.soa.notification.model.NotificationType;
import com.wallet.soa.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class NotificationServiceTests {

    @Autowired
    private NotificationService notificationService;

    @Test
    void testNotificationCreationAndRetrieval() {
        NotificationRequest request = NotificationRequest.builder()
                .userId(10L)
                .type(NotificationType.TRANSFER_RECEIVED)
                .title("Money Credited")
                .message("Received ₹500.00 from Wallet 1")
                .amount(new BigDecimal("500.00"))
                .referenceId("TXN-TEST-100")
                .build();

        NotificationResponse created = notificationService.sendNotification(request);
        assertNotNull(created);
        assertFalse(created.isReadStatus());
        assertEquals("Money Credited", created.getTitle());

        List<NotificationResponse> list = notificationService.getNotificationsByUser(10L);
        assertFalse(list.isEmpty());

        notificationService.markAsRead(created.getId());
        List<NotificationResponse> updatedList = notificationService.getNotificationsByUser(10L);
        assertTrue(updatedList.stream().anyMatch(n -> n.getId().equals(created.getId()) && n.isReadStatus()));
    }

    @Test
    void testNotificationForNonExistentUserReturnsEmptyList() {
        List<NotificationResponse> list = notificationService.getNotificationsByUser(999999L);
        assertNotNull(list);
        assertTrue(list.isEmpty());
    }
}
