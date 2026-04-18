package com.example.supervisionlivraisons.models;

public class LivraisonRetour {
    private int nocde;
    private String dateliv;
    private String etatliv;
    private String retourMotif;
    private String retourCommentaire;
    private String retourDateSignalement;
    private String retourDateValidation;
    private Integer retourSignalePar;
    private Integer retourValidePar;
    private boolean isNewRetourToAdmin;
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
        return etatliv != null ? etatliv : "";
    }

    public String getRetourMotif() {
        return retourMotif != null && !retourMotif.trim().isEmpty()
                ? retourMotif
                : "Aucun motif";
    }

    public String getRetourCommentaire() {
        return retourCommentaire != null && !retourCommentaire.trim().isEmpty()
                ? retourCommentaire
                : "";
    }

    public String getRetourDateSignalement() {
        return retourDateSignalement != null ? retourDateSignalement : "";
    }

    public String getRetourDateValidation() {
        return retourDateValidation != null ? retourDateValidation : "";
    }

    public Integer getRetourSignalePar() {
        return retourSignalePar;
    }

    public Integer getRetourValidePar() {
        return retourValidePar;
    }

    public boolean isNewRetourToAdmin() {
        return isNewRetourToAdmin;
    }

    public String getNomClientComplet() {
        String nom = nomclt != null ? nomclt.trim() : "";
        String prenom = prenomclt != null ? prenomclt.trim() : "";
        String full = (nom + " " + prenom).trim();
        return full.isEmpty() ? "Client inconnu" : full;
    }

    public String getNompers() {
        return nompers != null && !nompers.trim().isEmpty()
                ? nompers
                : "Livreur inconnu";
    }
}
