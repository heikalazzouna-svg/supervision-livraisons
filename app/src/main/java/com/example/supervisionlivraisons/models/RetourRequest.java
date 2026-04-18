package com.example.supervisionlivraisons.models;

public class RetourRequest {
    private final String motif;
    private final String commentaire;

    public RetourRequest(String motif, String commentaire) {
        this.motif = motif;
        this.commentaire = commentaire;
    }

    public String getMotif() {
        return motif;
    }

    public String getCommentaire() {
        return commentaire;
    }
}
