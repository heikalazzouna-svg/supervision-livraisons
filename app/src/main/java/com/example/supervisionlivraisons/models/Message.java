package com.example.supervisionlivraisons.models;

public class Message {
    private int    id;
    private int    senderId;
    private String senderNom;
    private int    nocde;
    private String telclt;
    private String message;
    private String dateMsg;

    // ✅ int au lieu de boolean — MySQL retourne 0 ou 1
    private int lu;

    public int    getId()        { return id; }
    public int    getSenderId()  { return senderId; }
    public String getSenderNom() {
        return senderNom != null ? senderNom : "";
    }
    public int    getNocde()     { return nocde; }
    public String getTelclt()    {
        return telclt != null ? telclt : "";
    }
    public String getMessage()   {
        return message != null ? message : "";
    }
    public String getDateMsg()   {
        return dateMsg != null ? dateMsg : "";
    }

    // ✅ Retourner boolean depuis int
    public boolean isLu() { return lu == 1; }
}