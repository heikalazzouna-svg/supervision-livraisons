
package com.example.supervisionlivraisons.models;

public class QRCodeResponse {
    private int    nocde;
    private String qrCode;
    private QRData data;

    public static class QRData {
        private int    nocde;
        private String client;
        private String tel;
        private String adresse;
        private double montant;
        private String etat;

        public int    getNocde()   { return nocde; }
        public String getClient()  { return client; }
        public String getTel()     { return tel; }
        public String getAdresse() { return adresse; }
        public double getMontant() { return montant; }
        public String getEtat()    { return etat; }
    }

    public int    getNocde()  { return nocde; }
    public String getQrCode() { return qrCode; }
    public QRData getData()   { return data; }
}