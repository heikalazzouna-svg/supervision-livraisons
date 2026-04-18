package com.example.supervisionlivraisons.models;

import java.util.List;

public class LivraisonDetailResponse {
    private LivraisonDetail    livraison;
    private List<ArticleLigne> articles;

    public LivraisonDetail    getLivraison() { return livraison; }
    public List<ArticleLigne> getArticles()  { return articles; }
}

