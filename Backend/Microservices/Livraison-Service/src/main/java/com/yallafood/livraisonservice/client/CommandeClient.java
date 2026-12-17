package com.yallafood.livraisonservice.client;

import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "COMMANDE-SERVICE")
public interface CommandeClient {

    @GetMapping("/commandes/validation")
    CommandeValidationResponse validate(
            @RequestParam("restaurantId") Integer restaurantId,
            @RequestParam("menuId") Integer menuId);
}
