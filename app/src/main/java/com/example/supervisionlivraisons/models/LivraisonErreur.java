package com.example.supervisionlivraisons.models;

public class LivraisonErreur {
    private int nocde;
    private String dateliv;
    private String etatliv;
    private String raisonErreur;
    private String nomclt;
    private String prenomclt;
    private String nompers;

    public int getNocde() {
        return nocde;
    }

    public String getDateliv() {
        return dateliv != null ? dateliv : "";
    }

    public String getEtatliv() {
        return etatliv != null ? etatliv : "Erreur";
    }

    public String getRaisonErreur() {
        return raisonErreur != null && !raisonErreur.trim().isEmpty()
                ? raisonErreur
                : "Aucune raison precisee";
    }

    public String getNomClientComplet() {
        String nom = nomclt != null ? nomclt.trim() : "";
        String prenom = prenomclt != null ? prenomclt.trim() : "";
        String full = (nom + " " + prenom).trim();
        return full.isEmpty() ? "Client inconnu" : full;
    }

    public String getNompers() {
        return nompers != null && !nompers.trim().isEmpty() ? nompers : "Livreur inconnu";
    }
}
