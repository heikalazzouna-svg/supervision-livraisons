package com.example.supervisionlivraisons.models;

public class Livraison {
    private int    nocde;
    private String dateliv;
    private String etatliv;
    private String modepay;
    private String nompers;
    private String prenompers;
    private String nomclt;
    private String prenomclt;
    private String adrclt;      // ✅ adresse client
    private String villeclt;
    private String code_postal; // ✅ code postal
    private String telclt;
    private double montant;
    private String remarques;   // ✅ remarques

    public int    getNocde()      { return nocde; }
    public String getDateliv()    { return dateliv; }
    public String getEtatliv()    { return etatliv; }
    public String getModepay()    { return modepay; }
    public String getNompers()    {
        return nompers != null ? nompers : ""; }
    public String getPrenompers() {
        return prenompers != null ? prenompers : ""; }
    public String getNomclt()     {
        return nomclt != null ? nomclt : ""; }
    public String getPrenomclt()  {
        return prenomclt != null ? prenomclt : ""; }
    public String getAdrclt()     {
        return adrclt != null ? adrclt : ""; }
    public String getVilleclt()   {
        return villeclt != null ? villeclt : ""; }
    public String getCodePostal() {
        return code_postal != null ? code_postal : ""; }
    public String getTelclt()     {
        return telclt != null ? telclt : ""; }
    public double getMontant()    { return montant; }
    public String getRemarques()  {
        return remarques != null ? remarques : ""; }

    // Adresse complète formatée
    public String getAdresseComplete() {
        StringBuilder sb = new StringBuilder();
        if (adrclt != null && !adrclt.isEmpty())
            sb.append(adrclt);
        if (villeclt != null && !villeclt.isEmpty()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(villeclt);
        }
        if (code_postal != null
                && !code_postal.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(code_postal);
        }
        return sb.length() > 0
                ? sb.toString()
                : "Adresse non renseignée";
    }
}