package com.example.supervisionlivraisons.livreur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.MessageRequest;
import com.example.supervisionlivraisons.utils.Constants;
import com.example.supervisionlivraisons.utils.SessionManager;

import org.json.JSONObject;

import io.socket.client.IO;
import io.socket.client.Socket;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MessagerieUrgenceFragment extends Fragment {

    private TextView tvTitre;
    private Button   btnMsg1, btnMsg2, btnMsg3, btnEnvoyer;
    private EditText etMessage;

    private Socket         socket;
    private ApiService     api;
    private SessionManager session;
    private int            nocde;
    private String         telclt;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_messagerie_urgence,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialisation vues
        tvTitre    = view.findViewById(R.id.tvTitre);
        btnMsg1    = view.findViewById(R.id.btnMsg1);
        btnMsg2    = view.findViewById(R.id.btnMsg2);
        btnMsg3    = view.findViewById(R.id.btnMsg3);
        btnEnvoyer = view.findViewById(R.id.btnEnvoyer);
        etMessage  = view.findViewById(R.id.etMessage);

        // Récupérer les arguments
        session = new SessionManager(requireContext());
        api     = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);
        nocde   = getArguments() != null
                ? getArguments().getInt("nocde") : 0;
        telclt  = getArguments() != null
                ? getArguments().getString("telclt") : "";

        tvTitre.setText("Message urgence — Cde #" + nocde);

        // Connexion Socket.IO
        connecterSocket();

        // Messages rapides
        btnMsg1.setText("Client ne répond pas au téléphone");
        btnMsg2.setText("Client refuse la commande");
        btnMsg3.setText("Adresse introuvable");

        String m1 = "URGENT — Client ne répond pas"
                + " | Cde #" + nocde
                + " | Tel : " + telclt;
        String m2 = "URGENT — Client refuse la commande"
                + " | Cde #" + nocde
                + " | Tel : " + telclt;
        String m3 = "URGENT — Adresse introuvable"
                + " | Cde #" + nocde
                + " | Tel : " + telclt;

        btnMsg1.setOnClickListener(v -> envoyerUrgence(m1));
        btnMsg2.setOnClickListener(v -> envoyerUrgence(m2));
        btnMsg3.setOnClickListener(v -> envoyerUrgence(m3));

        // Message personnalisé
        btnEnvoyer.setOnClickListener(v -> {
            String txt = etMessage.getText().toString().trim();
            if (txt.isEmpty()) {
                Toast.makeText(getContext(),
                        "Écrire un message",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            // Ajouter automatiquement les infos
            String msgComplet = txt
                    + " | Cde #" + nocde
                    + " | Tel client : " + telclt;
            envoyerUrgence(msgComplet);
        });
    }

    private void connecterSocket() {
        try {
            String serverUrl = Constants.BASE_URL
                    .replaceAll("/$", "");
            socket = IO.socket(serverUrl);
            socket.connect();
            socket.emit("join_room",
                    String.valueOf(session.getUserId()));
        } catch (Exception e) {
            if (getContext() != null)
                Toast.makeText(getContext(),
                        "Socket error : " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
        }
    }

    private void envoyerUrgence(String message) {

        // ✅ Désactiver les boutons pendant l'envoi
        btnMsg1.setEnabled(false);
        btnMsg2.setEnabled(false);
        btnMsg3.setEnabled(false);
        btnEnvoyer.setEnabled(false);

        // ✅ Sauvegarder dans MySQL via API
        MessageRequest request = new MessageRequest(
                nocde, telclt, message);

        api.envoyerMessage(request)
                .enqueue(new Callback<Void>() {

                    @Override
                    public void onResponse(@NonNull Call<Void> call,
                                           @NonNull Response<Void> r) {
                        if (!isAdded() || getContext() == null) return;

                        // Réactiver les boutons
                        btnMsg1.setEnabled(true);
                        btnMsg2.setEnabled(true);
                        btnMsg3.setEnabled(true);
                        btnEnvoyer.setEnabled(true);

                        if (r.isSuccessful()) {
                            Toast.makeText(getContext(),
                                    "✅ Message envoyé au contrôleur !",
                                    Toast.LENGTH_LONG).show();

                            etMessage.setText("");

                            // ✅ Aussi envoyer via Socket.IO
                            // pour notification temps réel
                            envoyerViaSocket(message);

                        } else {
                            Toast.makeText(getContext(),
                                    "❌ Erreur envoi : " + r.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call,
                                          @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;

                        // Réactiver les boutons
                        btnMsg1.setEnabled(true);
                        btnMsg2.setEnabled(true);
                        btnMsg3.setEnabled(true);
                        btnEnvoyer.setEnabled(true);

                        Toast.makeText(getContext(),
                                "❌ Erreur réseau : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void envoyerViaSocket(String message) {
        if (socket == null || !socket.connected()) return;
        try {
            JSONObject data = new JSONObject();
            data.put("nocde",      nocde);
            data.put("telclt",     telclt);
            data.put("message",    message);
            data.put("livreurNom", session.getNom());
            data.put("livreurId",  session.getUserId());
            socket.emit("send_urgence", data);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (socket != null) socket.disconnect();
    }
}
