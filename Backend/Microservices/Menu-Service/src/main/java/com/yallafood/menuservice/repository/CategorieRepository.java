package com.yallafood.menuservice.repository;

import com.yallafood.menuservice.entity.Categorie;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CategorieRepository extends MongoRepository<Categorie, String> {
    List<Categorie> findByMenuIdOrderByOrdreAsc(String menuId);

    List<Categorie> findAllByOrderByOrdreAsc();
}
