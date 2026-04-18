package com.example.supervisionlivraisons.controleur;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.RingtoneManager;
import android.os.Build;
import android.text.Layout;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.cardview.widget.CardView;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.ConversationRequest;
import com.example.supervisionlivraisons.models.ConversationResponse;
import com.example.supervisionlivraisons.utils.Constants;
import com.example.supervisionlivraisons.utils.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import io.socket.client.IO;
import io.socket.client.Socket;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ConversationFragment extends Fragment {

    private TextView     tvNomConv, tvAvatarConv;
    private TextView     tvStatutConv, btnRetour, btnNotification;
    private LinearLayout layoutMessages;
    private LinearLayout btnEnvoyer;
    private EditText     etMessage;
    private NestedScrollView scrollMessages;

    private ApiService     api;
    private SessionManager session;
    private Socket         socket;
    private int            livreurId;
    private String         nomLivreur;
    private boolean        notificationsEnabled = true;

    private static final String TAG = "CTRL_CONV";
    private static final String CHANNEL_ID = "messages_channel";
    private static final int NOTIFICATION_ID = 1001;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(
                R.layout.fragment_conversation,
                container, false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvNomConv     = view.findViewById(R.id.tvNomConv);
        tvAvatarConv  = view.findViewById(R.id.tvAvatarConv);
        tvStatutConv  = view.findViewById(R.id.tvStatutConv);
        btnRetour     = view.findViewById(R.id.btnRetour);
        btnNotification = view.findViewById(R.id.btnNotification);
        layoutMessages= view.findViewById(R.id.layoutMessages);
        btnEnvoyer    = view.findViewById(R.id.btnEnvoyer);
        etMessage     = view.findViewById(R.id.etMessage);
        scrollMessages= view.findViewById(R.id.scrollMessages);

        api     = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);
        session = new SessionManager(requireContext());

        // Creer notification channel
        creerCanalNotification();

        // Récupérer arguments
        if (getArguments() != null) {
            livreurId  = getArguments().getInt(
                    "livreurId", 0);
            nomLivreur = getArguments().getString(
                    "nomLivreur", "Livreur");
        }

        // Configurer header
        tvNomConv.setText(nomLivreur);
        String[] parts = nomLivreur.trim().split(" ");
        String initiales = parts[0].substring(0, 1)
                .toUpperCase();
        if (parts.length > 1)
            initiales += parts[1].substring(0, 1)
                    .toUpperCase();
        tvAvatarConv.setText(initiales);

        // Retour
        btnRetour.setOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        // Toggle notifications
        mettreAJourBoutonNotification();
        btnNotification.setOnClickListener(v -> {
            notificationsEnabled = !notificationsEnabled;
            mettreAJourBoutonNotification();
            Toast.makeText(getContext(),
                    notificationsEnabled 
                            ? "Notifications activées" 
                            : "Notifications désactivées",
                    Toast.LENGTH_SHORT).show();
        });

        // Charger messages
        chargerMessages();

        // Connexion Socket.IO
        connecterSocket();

        // Envoyer message
        btnEnvoyer.setOnClickListener(v -> {
            String txt = etMessage.getText()
                    .toString().trim();
            if (!txt.isEmpty()) envoyerMessage(txt);
        });
    }

    private void creerCanalNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Nouveaux messages";
            String description = "Notifications pour les nouveaux messages des livreurs";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, name, importance);
            channel.setDescription(description);
            channel.enableVibration(true);
            channel.enableLights(true);
            channel.setLightColor(Color.parseColor("#2563EB"));
            NotificationManager notificationManager =
                    requireContext().getSystemService(
                            NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void mettreAJourBoutonNotification() {
        btnNotification.setText(
                notificationsEnabled ? "🔔" : "🔕");
    }

    private void chargerMessages() {
        api.getConversation(livreurId)
                .enqueue(new Callback<ConversationResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<ConversationResponse> call,
                            @NonNull Response<ConversationResponse> r) {

                        if (!isAdded() || getContext() == null)
                            return;

                        if (r.isSuccessful() && r.body() != null) {
                            afficherMessages(
                                    r.body().getMessages());
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ConversationResponse> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null)
                            return;
                        Toast.makeText(getContext(),
                                "Erreur : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void afficherMessages(
            List<ConversationResponse.MessageItem> msgs) {
        if (!isAdded() || getContext() == null) return;
        layoutMessages.removeAllViews();

        int controleurId = session.getUserId();
        int bubbleMaxWidth = (int) (getResources()
                .getDisplayMetrics().widthPixels * 0.78f);

        for (ConversationResponse.MessageItem msg : msgs) {
            boolean estMoi =
                    msg.getSenderId() == controleurId;

            LinearLayout row = new LinearLayout(
                    requireContext());
            row.setOrientation(
                    LinearLayout.HORIZONTAL);
            row.setGravity(estMoi
                    ? Gravity.END : Gravity.START);
            LinearLayout.LayoutParams rowP =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            rowP.bottomMargin = dp(12);
            row.setLayoutParams(rowP);

            if (!estMoi) {
                // Avatar livreur
                TextView avLiv = new TextView(
                        requireContext());
                String[] p = nomLivreur.trim().split(" ");
                String ini = p[0].substring(0, 1)
                        .toUpperCase();
                if (p.length > 1)
                    ini += p[1].substring(0, 1)
                            .toUpperCase();
                avLiv.setText(ini);
                avLiv.setTextSize(11f);
                avLiv.setTypeface(null, Typeface.BOLD);
                avLiv.setTextColor(Color.WHITE);
                avLiv.setGravity(Gravity.CENTER);
                avLiv.setBackgroundColor(
                        couleur(R.color.semantic_orange));
                LinearLayout.LayoutParams avP =
                        new LinearLayout.LayoutParams(
                                dp(36), dp(36));
                avP.setMarginEnd(dp(8));
                avP.gravity = Gravity.BOTTOM;
                avLiv.setLayoutParams(avP);
                row.addView(avLiv);
            }

            // Bulle message avec CardView
            CardView cardBulle = new CardView(
                    requireContext());
            cardBulle.setRadius(dp(12));
            cardBulle.setCardElevation(dp(2));
            cardBulle.setBackgroundColor(
                    estMoi
                            ? couleur(R.color.surface_blue_soft)
                            : couleur(R.color.surface_card));
            LinearLayout.LayoutParams cardP =
                    new LinearLayout.LayoutParams(
                            bubbleMaxWidth,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            cardBulle.setLayoutParams(cardP);
            cardBulle.setUseCompatPadding(true);

            LinearLayout bulle = new LinearLayout(
                    requireContext());
            bulle.setOrientation(
                    LinearLayout.VERTICAL);
            bulle.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT));
            bulle.setPadding(dp(14), dp(10), dp(14), dp(10));
            cardBulle.addView(bulle);

            // Si message urgence → badge rouge
            if ("urgence".equals(msg.getType())) {
                TextView badge = new TextView(
                        requireContext());
                badge.setText("🚨 Urgence");
                badge.setTextSize(10f);
                badge.setTextColor(
                        couleur(R.color.semantic_red));
                badge.setBackgroundColor(
                        couleur(R.color.surface_red_soft));
                badge.setPadding(dp(6), dp(2), dp(6), dp(2));
                LinearLayout.LayoutParams bp =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams
                                        .WRAP_CONTENT,
                                LinearLayout.LayoutParams
                                        .WRAP_CONTENT);
                bp.bottomMargin = dp(4);
                badge.setLayoutParams(bp);
                bulle.addView(badge);
            }

            // Texte du message - IMPORTANT: setMaxLines(-1) pour afficher tout
            TextView tvMsg = new TextView(
                    requireContext());
            tvMsg.setText(msg.getMessage());
            tvMsg.setTextSize(14f);
            tvMsg.setMaxLines(Integer.MAX_VALUE);
            tvMsg.setEllipsize(null);
            tvMsg.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            tvMsg.setHorizontallyScrolling(false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                tvMsg.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
                tvMsg.setHyphenationFrequency(
                        Layout.HYPHENATION_FREQUENCY_NORMAL);
            }
            tvMsg.setTextColor(
                    couleur(R.color.text_strong));
            tvMsg.setLineSpacing(0f, 1.15f);
            bulle.addView(tvMsg);

            // Heure
            TextView tvHeure = new TextView(
                    requireContext());
            String dateStr = msg.getDateMsg();
            String heure = dateStr != null
                    && dateStr.length() >= 16
                    ? dateStr.substring(11, 16) : "—";
            tvHeure.setText(heure);
            tvHeure.setTextSize(11f);
            tvHeure.setTextColor(
                    couleur(R.color.text_muted));
            tvHeure.setGravity(Gravity.END);
            LinearLayout.LayoutParams heureP =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            heureP.topMargin = dp(4);
            tvHeure.setLayoutParams(heureP);
            bulle.addView(tvHeure);

                        row.addView(cardBulle);

            if (estMoi) {
                // Avatar contrôleur
                TextView avCtrl = new TextView(
                        requireContext());
                String nomCtrl = session.getNom();
                String iniCtrl = nomCtrl != null
                        && !nomCtrl.isEmpty()
                        ? nomCtrl.substring(0, 1)
                        .toUpperCase() + "D"
                        : "AD";
                avCtrl.setText(iniCtrl);
                avCtrl.setTextSize(11f);
                avCtrl.setTypeface(null, Typeface.BOLD);
                avCtrl.setTextColor(Color.WHITE);
                avCtrl.setGravity(Gravity.CENTER);
                avCtrl.setBackgroundColor(
                        couleur(R.color.semantic_blue));
                LinearLayout.LayoutParams avCP =
                        new LinearLayout.LayoutParams(
                                dp(36), dp(36));
                avCP.setMarginStart(dp(8));
                avCP.gravity = Gravity.BOTTOM;
                avCtrl.setLayoutParams(avCP);
                row.addView(avCtrl);
            }

            layoutMessages.addView(row);
        }

        // Scroll en bas
        scrollMessages.post(() ->
                scrollMessages.fullScroll(View.FOCUS_DOWN));
    }

    private void envoyerMessage(String message) {
        ConversationRequest request =
                new ConversationRequest(message);

        api.envoyerConversation(livreurId, request)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<Void> call,
                            @NonNull Response<Void> r) {
                        if (!isAdded() || getContext() == null)
                            return;

                        if (r.isSuccessful()) {
                            etMessage.setText("");

                            // Envoyer via Socket.IO
                            if (socket != null
                                    && socket.connected()) {
                                try {
                                    JSONObject data =
                                            new JSONObject();
                                    data.put("receiverId",
                                            livreurId);
                                    data.put("livreurId",
                                            livreurId);
                                    data.put("receiverRoom",
                                            "user_" + livreurId);
                                    data.put("message", message);
                                    data.put("expediteur",
                                            session.getNom());
                                    socket.emit(
                                            "send_private_message", data);
                                    Log.d(TAG, "Socket send_private_message -> " + data);
                                } catch (Exception e) {
                                    Log.e(TAG, "Erreur envoi socket", e);
                                }
                            } else {
                                Log.w(TAG, "Socket indisponible lors de l'envoi");
                            }

                            // Ajouter message localement
                            ajouterMessageLocal(message);
                        }
                    }
                    @Override
                    public void onFailure(
                            @NonNull Call<Void> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null)
                            return;
                        Toast.makeText(getContext(),
                                "Erreur : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void ajouterMessageLocal(String message) {
        if (!isAdded() || getContext() == null) return;
        int bubbleMaxWidth = (int) (getResources()
                .getDisplayMetrics().widthPixels * 0.78f);

        LinearLayout row = new LinearLayout(
                requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        LinearLayout.LayoutParams rowP =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        rowP.bottomMargin = dp(12);
        row.setLayoutParams(rowP);

        CardView cardBulle = new CardView(
                requireContext());
        cardBulle.setRadius(dp(12));
        cardBulle.setCardElevation(dp(2));
        cardBulle.setBackgroundColor(
                couleur(R.color.surface_blue_soft));
        LinearLayout.LayoutParams cardP =
                new LinearLayout.LayoutParams(
                        bubbleMaxWidth,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        cardBulle.setLayoutParams(cardP);
        cardBulle.setUseCompatPadding(true);

        LinearLayout bulle = new LinearLayout(
                requireContext());
        bulle.setOrientation(LinearLayout.VERTICAL);
        bulle.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
        bulle.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(message);
        tvMsg.setTextSize(14f);
        tvMsg.setMaxLines(Integer.MAX_VALUE);
        tvMsg.setEllipsize(null);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        tvMsg.setHorizontallyScrolling(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            tvMsg.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
            tvMsg.setHyphenationFrequency(
                    Layout.HYPHENATION_FREQUENCY_NORMAL);
        }
        tvMsg.setTextColor(couleur(R.color.text_strong));
        tvMsg.setLineSpacing(0f, 1.15f);

        SimpleDateFormat sdf = new SimpleDateFormat(
                "HH:mm", Locale.getDefault());
        TextView tvH = new TextView(requireContext());
        tvH.setText(sdf.format(new Date()));
        tvH.setTextSize(11f);
        tvH.setTextColor(couleur(R.color.text_muted));
        tvH.setGravity(Gravity.END);
        LinearLayout.LayoutParams heureP =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        heureP.topMargin = dp(4);
        tvH.setLayoutParams(heureP);

        bulle.addView(tvMsg);
        bulle.addView(tvH);
        cardBulle.addView(bulle);
        row.addView(cardBulle);
        layoutMessages.addView(row);

        scrollMessages.post(() ->
                scrollMessages.fullScroll(View.FOCUS_DOWN));
    }

    private void connecterSocket() {
        try {
            String url = Constants.BASE_URL
                    .replaceAll("/$", "");
            socket = IO.socket(url);
            socket.connect();
            socket.on(Socket.EVENT_CONNECT, args -> {
                socket.emit("join_controleur");
                socket.emit("join_room",
                        String.valueOf(session.getUserId()));
                socket.emit("join_room",
                        "user_" + session.getUserId());
                Log.d(TAG, "Socket connecté, rooms rejointes: "
                        + session.getUserId() + " / user_" + session.getUserId());
            });

            // Recevoir messages urgence
            socket.on("receive_urgence", args -> {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        JSONObject data =
                                (JSONObject) args[0];
                        int sid = data.getInt("livreurId");
                        if (sid == livreurId) {
                            chargerMessages();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            });

            // Recevoir messages normaux des livreurs
            socket.on("receive_private_message", args -> {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        JSONObject data =
                                (JSONObject) args[0];
                        int senderId = data.getInt("livreurId");
                        String messageText = data.getString("message");
                        
                        if (senderId == livreurId) {
                            chargerMessages();
                            
                            // Afficher notification si activées
                            if (notificationsEnabled) {
                                afficherNotification(
                                        nomLivreur,
                                        messageText);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Erreur réception message", e);
                    }
                });
            });
        } catch (Exception e) {
            Log.e(TAG, "Erreur connexion socket", e);
        }
    }

    private void afficherNotification(
            String titre, String message) {
        if (!isAdded() || getContext() == null) return;

        // Verifier permission pour Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "Permission notification refusée");
                return;
            }
        }

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        requireContext(), CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_background)
                        .setContentTitle("📬 " + titre)
                        .setContentText(message)
                        .setAutoCancel(true)
                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH)
                        .setSound(RingtoneManager
                                .getDefaultUri(
                                        RingtoneManager.TYPE_NOTIFICATION))
                        .setVibrate(new long[]{0, 250, 250, 250})
                        .setLights(0xFF2563EB, 1000, 2000);

        NotificationManager nm =
                requireContext().getSystemService(
                        NotificationManager.class);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, builder.build());
        }
    }

    private int couleur(int colorRes) {
        return ContextCompat.getColor(
                requireContext(), colorRes);
    }

    private int dp(int value) {
        return (int) (value * requireContext()
                .getResources()
                .getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (socket != null) socket.disconnect();
    }
}