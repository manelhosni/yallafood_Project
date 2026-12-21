package com.yallafood.commandeservice.client;

import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.MenuListResponse;
import com.yallafood.commandeservice.dto.PlatResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "MENU-SERVICE")
public interface MenuClient {

    @GetMapping("/menus/{id}")
    MenuResponse findMenuById(@PathVariable("id") String id);

    @GetMapping("/menus/plats/{platId}")
    PlatResponse findPlatById(@PathVariable("platId") String platId);

    @GetMapping("/menus")
    MenuListResponse findMenusByRestaurantId(@RequestParam("restaurantId") Integer restaurantId);
}
