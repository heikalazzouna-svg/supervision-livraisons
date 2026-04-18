package com.example.supervisionlivraisons.models;

public class ConversationRequest {
    private String message;

    public ConversationRequest(String message) {
        this.message = message;
    }

    public String getMessage() { return message; }
}