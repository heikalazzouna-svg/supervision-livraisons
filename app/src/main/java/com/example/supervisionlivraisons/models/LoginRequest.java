package com.example.supervisionlivraisons.models;

public class LoginRequest {
    private String email;
    private String motP;

    public LoginRequest(String email, String motP) {
        this.email = email;
        this.motP  = motP;
    }

    public String getEmail() { return email; }
    public String getMotP()  { return motP; }
}