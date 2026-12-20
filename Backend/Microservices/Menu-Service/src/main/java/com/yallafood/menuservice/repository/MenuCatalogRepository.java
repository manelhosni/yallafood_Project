package com.yallafood.menuservice.repository;

import com.yallafood.menuservice.entity.Menu;
import com.yallafood.menuservice.entity.StatutMenu;
import java.util.List;

public interface MenuCatalogRepository {
    List<Menu> findCatalog(Integer restaurantId, StatutMenu statut, String search);
}
