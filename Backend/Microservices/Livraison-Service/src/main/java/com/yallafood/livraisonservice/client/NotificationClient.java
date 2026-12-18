package com.yallafood.livraisonservice.client;

import com.yallafood.livraisonservice.dto.NotificationRequest;
import com.yallafood.livraisonservice.dto.NotificationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "NOTIFICATION-SERVICE")
public interface NotificationClient {

    @PostMapping("/notifications")
    NotificationResponse send(@RequestBody NotificationRequest request);
}
