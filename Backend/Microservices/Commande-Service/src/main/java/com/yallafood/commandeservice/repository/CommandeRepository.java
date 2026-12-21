package com.yallafood.commandeservice.repository;

import com.yallafood.commandeservice.entity.Commande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommandeRepository extends JpaRepository<Commande, Long> {

    List<Commande> findAllByClientIdOrderByDateCommandeDesc(String clientId);

    List<Commande> findAllByRestaurantIdInOrderByDateCommandeDesc(List<Integer> restaurantIds);

    Optional<Commande> findByIdempotencyKey(String idempotencyKey);
}
