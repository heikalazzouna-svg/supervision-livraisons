package com.example.supervisionlivraisons.models;

public class Driver {
    private int idpers;
    private String nompers;
    private String prenompers;
    private String codeposte;

    public Driver() {}

    public Driver(int idpers, String nompers, String prenompers, String codeposte) {
        this.idpers = idpers;
        this.nompers = nompers;
        this.prenompers = prenompers;
        this.codeposte = codeposte;
    }

    public int getIdpers() { return idpers; }
    public String getNompers() { return nompers != null ? nompers : ""; }
    public String getPrenompers() { return prenompers != null ? prenompers : ""; }
    public String getCodeposte() { return codeposte != null ? codeposte : ""; }

    public String getFullName() {
        return getNompers() + " " + getPrenompers();
    }

    public void setIdpers(int idpers) { this.idpers = idpers; }
    public void setNompers(String nompers) { this.nompers = nompers; }
    public void setPrenompers(String prenompers) { this.prenompers = prenompers; }
    public void setCodeposte(String codeposte) { this.codeposte = codeposte; }
}
