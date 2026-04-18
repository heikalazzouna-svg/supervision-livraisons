package com.example.supervisionlivraisons.models;

public class LoginResponse {
    private String   token;
    private UserInfo user;

    public String   getToken() { return token; }
    public UserInfo getUser()  { return user; }

    public static class UserInfo {
        private int    id;
        private String nom;
        private String email;  // ✅ NOUVEAU
        private String role;

        public int    getId()    { return id; }
        public String getNom()   { return nom  != null ? nom  : ""; }
        public String getEmail() { return email != null ? email : ""; } // ✅ NOUVEAU
        public String getRole()  { return role != null ? role : ""; }
    }
}