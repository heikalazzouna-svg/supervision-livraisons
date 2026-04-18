package com.example.supervisionlivraisons.models;

public class UpdateRequest {
    private String etatliv;
    private String remarques;
    public UpdateRequest(String etatliv, String remarques) {
        this.etatliv = etatliv; this.remarques = remarques;
    }
}
