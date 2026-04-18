package com.example.supervisionlivraisons.models;

import java.util.List;

public class Statistiques {

    public static class RetourMotifStat {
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

    public static class EtatStat {
        private String etatliv;
        private int    total;
        public String getEtatliv() { return etatliv; }
        public int    getTotal()   { return total; }
    }

    public static class LivreurStat {
        private String nompers;
        private int    total;
        private int    livres;
        public String getNompers() { return nompers; }
        public int    getTotal()   { return total; }
        public int    getLivres()  { return livres; }
    }

    // ✅ NOUVEAU
    public static class HistoriqueJour {
        private String jour;
        private int    total;
        private int    livres;
        public String getJour()   { return jour; }
        public int    getTotal()  { return total; }
        public int    getLivres() { return livres; }
    }

    private List<EtatStat>      etats;
    private List<LivreurStat>   parLivreur;
    private List<HistoriqueJour> historique7j;
    private List<RetourMotifStat> retoursParMotif;
    private int    taux;
    private int    totalMois;
    private int    totalJour;
    private double montantJour;

    public List<EtatStat>       getEtats()        { return etats; }
    public List<LivreurStat>    getParLivreur()   { return parLivreur; }
    public List<HistoriqueJour> getHistorique7j() { return historique7j; }
    public List<RetourMotifStat> getRetoursParMotif() { return retoursParMotif; }
    public int    getTaux()        { return taux; }
    public int    getTotalMois()   { return totalMois; }
    public int    getTotalJour()   { return totalJour; }
    public double getMontantJour() { return montantJour; }
}