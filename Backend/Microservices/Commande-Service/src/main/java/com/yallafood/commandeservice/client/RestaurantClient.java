package com.yallafood.commandeservice.client;

import com.yallafood.commandeservice.dto.RestaurantResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "RESTAURANT-SERVICE")
public interface RestaurantClient {

    @GetMapping("/restaurants/{id}")
    RestaurantResponse findById(@PathVariable("id") Integer id);

    @GetMapping("/restaurants/mine")
    List<RestaurantResponse> findMyRestaurants();
}
