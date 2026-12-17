package com.yallafood.admindashboard.dto;

public record RestaurateurOption(Integer id, String nom, String prenom, String email, String telephone) {

    public String displayName() {
        return prenom + " " + nom + " (" + email + ")";
    }
}
