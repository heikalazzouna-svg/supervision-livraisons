package com.example.supervisionlivraisons.models;

import java.util.List;
public class LivraisonDetail {
    // Champs livraison
    private int    nocde;
    private String dateliv, etatliv, modepay, remarques;
    private String nomclt, telclt, adrclt, villeclt, code_postal;
    private String livreurNom;
    // Getters
    public int    getNocde()      { return nocde; }
    public String getEtatliv()    { return etatliv; }
    public String getModepay()    { return modepay; }
    public String getRemarques()  { return remarques; }
    public String getNomclt()     { return nomclt; }
    public String getTelclt()     { return telclt; }
    public String getAdrclt()     { return adrclt; }
    public String getVilleclt()   { return villeclt; }
    public String getCodePostal() { return code_postal; }
}

