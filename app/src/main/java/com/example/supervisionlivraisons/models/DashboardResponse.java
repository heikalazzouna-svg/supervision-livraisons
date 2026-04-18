package com.example.supervisionlivraisons.models;

import java.util.List;
public class DashboardResponse {
    private List<StatLivreur> parLivreur;
    private List<StatClient>  parClient;
    private List<LivraisonErreur> livraisonsErreur;
    private List<LivraisonRetour> retoursEnAttente;
    private List<RetourMotifStat> retoursParMotif;
    private AdminNotificationStatus adminNotificationStatus;

    public List<StatLivreur> getParLivreur() { return parLivreur; }
    public List<StatClient>  getParClient()  { return parClient; }
    public List<LivraisonErreur> getLivraisonsErreur() {
        return livraisonsErreur;
    }

    public List<LivraisonRetour> getRetoursEnAttente() {
        return retoursEnAttente;
    }

    public List<RetourMotifStat> getRetoursParMotif() {
        return retoursParMotif;
    }

    public AdminNotificationStatus getAdminNotificationStatus() {
        return adminNotificationStatus;
    }
}

