package com.example.supervisionlivraisons.models;

public class MessageControleur {
    private int    id;
    private String message;
    private String dateMsg;
    private int    lu;

    public int     getId()      { return id; }
    public String  getMessage() { return message != null ? message : ""; }
    public String  getDateMsg() { return dateMsg != null ? dateMsg : ""; }
    public boolean isLu()       { return lu == 1; }
}