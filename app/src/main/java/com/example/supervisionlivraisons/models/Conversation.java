package com.example.supervisionlivraisons.models;

public class Conversation {
    private int    livreurId;
    private String nom;
    private String prenom;
    private String telephone;
    private String dernierMsg;
    private String dateMsg;
    private int    nonLus;

    public int    getLivreurId()  { return livreurId; }
    public String getNom()        {
        return nom != null ? nom : ""; }
    public String getPrenom()     {
        return prenom != null ? prenom : ""; }
    public String getTelephone()  {
        return telephone != null ? telephone : ""; }
    public String getDernierMsg() {
        return dernierMsg != null ? dernierMsg : ""; }
    public String getDateMsg()    {
        return dateMsg != null ? dateMsg : ""; }
    public int    getNonLus()     { return nonLus; }
}