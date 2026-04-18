package com.example.supervisionlivraisons.models;

import java.util.List;

public class ConversationResponse {

    public static class LivreurInfo {
        private int    idpers;
        private String nompers;
        private String prenompers;
        private String telpers;

        public int    getIdpers()     { return idpers; }
        public String getNompers()    {
            return nompers != null ? nompers : ""; }
        public String getPrenompers() {
            return prenompers != null ? prenompers : ""; }
        public String getTelpers()    {
            return telpers != null ? telpers : ""; }
    }

    public static class MessageItem {
        private int     id;
        private int     senderId;
        private int     receiverId;
        private String  senderNom;
        private String  message;
        private String  dateMsg;
        private int     lu;
        private String  type;

        public int    getId()        { return id; }
        public int    getSenderId()  { return senderId; }
        public String getSenderNom(){
            return senderNom != null ? senderNom : ""; }
        public String getMessage()  {
            return message != null ? message : ""; }
        public String getDateMsg()  {
            return dateMsg != null ? dateMsg : ""; }
        public int    getLu()       { return lu; }
        public String getType()     {
            return type != null ? type : "normal"; }
    }

    private LivreurInfo        livreur;
    private List<MessageItem>  messages;

    public LivreurInfo       getLivreur()  { return livreur; }
    public List<MessageItem> getMessages() { return messages; }
}