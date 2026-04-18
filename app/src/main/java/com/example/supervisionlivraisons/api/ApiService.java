package com.example.supervisionlivraisons.api;

import com.example.supervisionlivraisons.models.Conversation;
import com.example.supervisionlivraisons.models.ConversationRequest;
import com.example.supervisionlivraisons.models.ConversationResponse;
import com.example.supervisionlivraisons.models.AdminNotificationStatus;
import com.example.supervisionlivraisons.models.DashboardResponse;
import com.example.supervisionlivraisons.models.Driver;
import com.example.supervisionlivraisons.models.Livraison;
import com.example.supervisionlivraisons.models.LivraisonDetailResponse;
import com.example.supervisionlivraisons.models.LoginRequest;
import com.example.supervisionlivraisons.models.LoginResponse;
import com.example.supervisionlivraisons.models.Message;
import com.example.supervisionlivraisons.models.MessageControleur;
import com.example.supervisionlivraisons.models.MessageRequest;
import com.example.supervisionlivraisons.models.RetourRequest;
import com.example.supervisionlivraisons.models.Statistiques;
import com.example.supervisionlivraisons.models.UpdateRequest;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ══════════════════════════════
    // Authentification
    // ══════════════════════════════
    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    // ══════════════════════════════
    // Contrôleur
    // ══════════════════════════════
    @GET("api/livraisons/all")
    Call<List<Livraison>> getAllLivraisons(
            @Query("dateDebut") String dateDebut,
            @Query("dateFin")   String dateFin
    );

    @GET("api/livraisons/jour")
    Call<List<Livraison>> getLivraisonsJour(
            @Query("etatliv") String etatliv,
            @Query("livreur") Integer livreur,
            @Query("noclt")   Integer noclt,
            @Query("nocde")   Integer nocde
    );

    @GET("api/livraisons/non-assignees")
    Call<List<Livraison>> getLivraisonsNonAssignees(
            @Query("etatliv") String etatliv,
            @Query("noclt")   Integer noclt,
            @Query("nocde")   Integer nocde,
            @Query("dateDebut") String dateDebut,
            @Query("dateFin")   String dateFin
    );

    @GET("api/livraisons/drivers")
    Call<List<Driver>> getListDrivers();

    @PUT("api/livraisons/{nocde}/assign")
    Call<Void> assignDriverToOrder(
            @Path("nocde") int nocde,
            @Body Map<String, Object> body
    );

    @PUT("api/livraisons/{nocde}/reject")
    Call<Void> rejectLivraison(
            @Path("nocde") int nocde,
            @Body Map<String, Object> body
    );

    @DELETE("api/livraisons/{nocde}/archive")
    Call<Void> archiveRejectedLivraison(
            @Path("nocde") int nocde
    );

    @GET("api/livraisons/search")
    Call<List<Livraison>> searchLivraisons(
            @Query("date")    String date,
            @Query("livreur") String livreur
    );

    @GET("api/livraisons/dashboard")
    Call<DashboardResponse> getDashboard();

        @GET("api/livraisons/retours/en-attente")
        Call<DashboardResponse> getRetoursEnAttente();

    @GET("api/livraisons/statistiques")
    Call<Statistiques> getStatistiques();

        @GET("api/livraisons/retours/statistiques")
        Call<Statistiques> getRetoursStatistiques();

        @GET("api/livraisons/notifications/admin-status")
        Call<AdminNotificationStatus> getAdminNotificationStatus();

        @POST("api/livraisons/notifications/messages/clear")
        Call<Map<String, Object>> clearAdminMessageNotifications();

        @POST("api/livraisons/notifications/retours/viewed")
        Call<Map<String, Object>> markAdminRetoursViewed(@Body Map<String, List<Integer>> body);

    // ══════════════════════════════
    // Livreur
    // ══════════════════════════════
    @GET("api/livraisons/mes-livraisons")
    Call<List<Livraison>> getMesLivraisons();

    @GET("api/livraisons/{nocde}")
    Call<LivraisonDetailResponse> getDetail(
            @Path("nocde") int nocde
    );

    @PUT("api/livraisons/{nocde}")
    Call<Void> updateLivraison(
            @Path("nocde") int nocde,
            @Body UpdateRequest body
    );

    @POST("api/livraisons/{nocde}/retour")
    Call<Void> signalerRetour(
            @Path("nocde") int nocde,
            @Body RetourRequest body
    );

    @POST("api/livraisons/{nocde}/retour/valider")
    Call<Void> validerRetourDepot(
            @Path("nocde") int nocde,
            @Body RetourRequest body
    );

    // ══════════════════════════════
    // Messages urgence Livreur → Contrôleur
    // ══════════════════════════════
    @POST("api/livraisons/messages")
    Call<Void> envoyerMessage(@Body MessageRequest request);

    @GET("api/livraisons/messages")
    Call<List<Message>> getMessages();

    @PUT("api/livraisons/messages/{id}")
    Call<Void> marquerLu(@Path("id") int id);

    // ══════════════════════════════
    // Messages Contrôleur → Livreurs
    // ══════════════════════════════
    @POST("api/livraisons/messages-controleur")
    Call<Void> envoyerMessageControleur(
            @Body MessageRequest request);

    @GET("api/livraisons/messages-controleur")
    Call<List<MessageControleur>> getMessagesControleur();

    // ══════════════════════════════
    // Conversations individuelles (Nouveau)
    // ══════════════════════════════
    @GET("api/livraisons/conversations")
    Call<List<Conversation>> getConversations();

        @GET("api/livraisons/conversations/unread-count")
        Call<Map<String, Integer>> getUnreadConversationCount();

    @GET("api/livraisons/conversations/{livreurId}")
    Call<ConversationResponse> getConversation(
            @Path("livreurId") int livreurId
    );

    @POST("api/livraisons/conversations/{livreurId}")
    Call<Void> envoyerConversation(
            @Path("livreurId") int livreurId,
            @Body ConversationRequest request
    );
}