package com.yallafood.commandeservice.entity;

import java.util.EnumSet;
import java.util.Set;

public enum StatutCommande {
    EN_ATTENTE,
    ACCEPTEE,
    EN_PREPARATION,
    PRETE,
    EN_LIVRAISON,
    LIVREE,
    ANNULEE;

    public boolean peutEvoluerVers(StatutCommande suivant) {
        return transitions().get(this).contains(suivant);
    }

    private static java.util.Map<StatutCommande, Set<StatutCommande>> transitions() {
        return java.util.Map.of(
                EN_ATTENTE, EnumSet.of(ACCEPTEE, ANNULEE),
                ACCEPTEE, EnumSet.of(EN_PREPARATION, ANNULEE),
                EN_PREPARATION, EnumSet.of(PRETE),
                PRETE, EnumSet.of(EN_LIVRAISON),
                EN_LIVRAISON, EnumSet.of(LIVREE),
                LIVREE, EnumSet.noneOf(StatutCommande.class),
                ANNULEE, EnumSet.noneOf(StatutCommande.class));
    }
}
