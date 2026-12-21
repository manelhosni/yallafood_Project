package com.yallafood.commandeservice.dto;

import java.util.List;

public record MenuListResponse(String instance_port, List<MenuResponse.Menu> menus) {
}
