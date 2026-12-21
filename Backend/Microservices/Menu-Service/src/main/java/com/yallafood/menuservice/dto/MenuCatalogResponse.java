package com.yallafood.menuservice.dto;

import com.yallafood.menuservice.entity.Menu;

import java.util.List;

public record MenuCatalogResponse(
        String instance_port,
        List<Menu> menus) {
}
