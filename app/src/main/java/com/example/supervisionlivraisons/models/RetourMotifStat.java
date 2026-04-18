package com.example.supervisionlivraisons.models;

public class RetourMotifStat {
    private String motif;
    private int total;

    public String getMotif() {
        return motif != null && !motif.trim().isEmpty()
                ? motif
                : "Non renseigné";
    }

    public int getTotal() {
        return total;
    }
}