package com.yallafood.restaurantservice.repository;

import com.yallafood.restaurantservice.entity.Restaurateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RestaurateurRepository extends JpaRepository<Restaurateur, Integer> {
}
