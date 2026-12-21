package com.yallafood.admindashboard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class NotificationAdminForm {

    @NotBlank(message = "L'identifiant du destinataire est obligatoire.")
    @Size(max = 100, message = "L'identifiant du destinataire ne peut pas dépasser 100 caractères.")
    private String userId;

    @NotBlank(message = "Le type de notification est obligatoire.")
    @Size(max = 50)
    @Pattern(regexp = "[A-Z][A-Z0-9_]*", message = "Le type doit contenir des majuscules, chiffres ou tirets bas.")
    private String type;

    @Size(max = 150, message = "Le titre ne peut pas dépasser 150 caractères.")
    private String titre;

    @NotBlank(message = "Le message est obligatoire.")
    @Size(max = 2000, message = "Le message ne peut pas dépasser 2000 caractères.")
    private String message;

    @Size(max = 100, message = "La référence ne peut pas dépasser 100 caractères.")
    private String referenceId;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public static NotificationAdminForm from(NotificationAdminDto notification) {
        NotificationAdminForm form = new NotificationAdminForm();
        form.setUserId(notification.userId());
        form.setType(notification.type());
        form.setTitre(notification.titre());
        form.setMessage(notification.message());
        form.setReferenceId(notification.referenceId());
        return form;
    }
}
