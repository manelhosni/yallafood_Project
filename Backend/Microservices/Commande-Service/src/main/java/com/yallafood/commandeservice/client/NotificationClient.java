package com.yallafood.commandeservice.client;

import com.yallafood.commandeservice.dto.NotificationRequest;
import com.yallafood.commandeservice.dto.NotificationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "NOTIFICATION-SERVICE")
public interface NotificationClient {

    @PostMapping("/notifications")
    NotificationResponse send(@RequestBody NotificationRequest request);
}
