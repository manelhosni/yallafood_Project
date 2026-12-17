package com.yallafood.commandeservice.client;

import com.yallafood.commandeservice.dto.MenuResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "MENU-SERVICE")
public interface MenuClient {

    @GetMapping("/menus/{id}")
    MenuResponse findById(@PathVariable("id") Integer id);
}
