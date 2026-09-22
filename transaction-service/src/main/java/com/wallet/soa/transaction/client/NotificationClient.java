package com.wallet.soa.transaction.client;

import com.wallet.soa.transaction.dto.NotificationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "notification-service")
public interface NotificationClient {

    @PostMapping("/api/notifications")
    Map<String, Object> sendNotification(@RequestBody NotificationDto request);
}
