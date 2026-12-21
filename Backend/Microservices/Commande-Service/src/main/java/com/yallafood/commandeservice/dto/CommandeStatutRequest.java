package com.yallafood.commandeservice.dto;

import com.yallafood.commandeservice.entity.StatutCommande;
import jakarta.validation.constraints.NotNull;

public record CommandeStatutRequest(@NotNull StatutCommande statut) {
}
