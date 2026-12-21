package com.yallafood.menuservice.dto;

import com.yallafood.menuservice.entity.Categorie;
import com.yallafood.menuservice.entity.Plat;

import java.util.List;

public record CategorieCompleteResponse(Categorie categorie, List<Plat> plats) {
}
