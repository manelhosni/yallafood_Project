package com.yallafood.menuservice.repository;

import com.yallafood.menuservice.entity.Menu;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MenuRepository extends MongoRepository<Menu, String> {
    List<Menu> findByRestaurantId(Integer restaurantId);

    List<Menu> findByCategorieIdsContaining(String categorieId);
}
