package com.yallafood.menuservice.repository;

import com.yallafood.menuservice.entity.Plat;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PlatRepository extends MongoRepository<Plat, String> {
    List<Plat> findByCategorieId(String categorieId);

    List<Plat> findByMenuId(String menuId);

    List<Plat> findByCategorieIdsContaining(String categorieId);

    void deleteByCategorieId(String categorieId);
}
