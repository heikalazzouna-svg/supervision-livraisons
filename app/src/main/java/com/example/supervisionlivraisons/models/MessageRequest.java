package com.example.supervisionlivraisons.models;

public class MessageRequest {
    private int    nocde;
    private String telclt;
    private String message;

    public MessageRequest(int nocde, String telclt, String message) {
        this.nocde   = nocde;
        this.telclt  = telclt;
        this.message = message;
    }

    public int    getNocde()   { return nocde; }
    public String getTelclt()  { return telclt; }
    public String getMessage() { return message; }
}