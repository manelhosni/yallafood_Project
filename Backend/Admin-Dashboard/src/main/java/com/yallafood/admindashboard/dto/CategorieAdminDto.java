package com.yallafood.admindashboard.dto;

import java.util.List;

public record CategorieAdminDto(String id, String menuId, String nom, int ordre, List<PlatAdminDto> plats) {
}
