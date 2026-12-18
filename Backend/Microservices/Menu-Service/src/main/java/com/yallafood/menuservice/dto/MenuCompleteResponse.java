package com.yallafood.menuservice.dto;

import com.yallafood.menuservice.entity.Menu;

import java.util.List;

public record MenuCompleteResponse(Menu menu, List<CategorieCompleteResponse> categories) {
}
