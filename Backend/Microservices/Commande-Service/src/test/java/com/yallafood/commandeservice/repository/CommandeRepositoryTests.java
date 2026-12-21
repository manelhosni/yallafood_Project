package com.yallafood.commandeservice.repository;

import com.yallafood.commandeservice.entity.Commande;
import com.yallafood.commandeservice.entity.LigneCommande;
import com.yallafood.commandeservice.entity.ModeCommande;
import com.yallafood.commandeservice.entity.StatutCommande;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class CommandeRepositoryTests {

    @Autowired
    private CommandeRepository commandeRepository;

    @Test
    void persistsCommandeAndItsLinesInH2() {
        Commande commande = new Commande(
                "client-1",
                3,
                ModeCommande.LIVRAISON,
                "10 rue de Tunis",
                new BigDecimal("3.50"),
                new BigDecimal("23.70"),
                Instant.now(),
                StatutCommande.EN_ATTENTE);
        commande.ajouterLigne(new LigneCommande(
                "plat-7", 2, new BigDecimal("10.10"), new BigDecimal("20.20")));

        Commande saved = commandeRepository.saveAndFlush(commande);
        commandeRepository.flush();
        Commande loaded = commandeRepository.findById(saved.getId()).orElseThrow();

        assertTrue(loaded.getId() > 0);
        assertEquals("client-1", loaded.getClientId());
        assertEquals(new BigDecimal("23.70"), loaded.getMontantTotal());
        assertEquals(1, loaded.getLignesCommande().size());
        assertEquals("plat-7", loaded.getLignesCommande().get(0).getPlatId());
        assertEquals(1, commandeRepository.findAllByClientIdOrderByDateCommandeDesc("client-1").size());
    }
}
