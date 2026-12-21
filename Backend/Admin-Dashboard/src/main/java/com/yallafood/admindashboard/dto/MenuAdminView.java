package com.yallafood.admindashboard.dto;

import java.util.List;

public record MenuAdminView(MenuAdminDto menu, List<CategorieAdminDto> categories) {
}
