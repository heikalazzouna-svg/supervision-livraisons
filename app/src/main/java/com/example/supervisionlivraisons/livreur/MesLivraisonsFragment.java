package com.example.supervisionlivraisons.livreur;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.adapter.LivraisonAdapter;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.auth.LoginActivity;
import com.example.supervisionlivraisons.models.Livraison;
import com.example.supervisionlivraisons.utils.Constants;
import com.example.supervisionlivraisons.utils.SessionManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import io.socket.client.IO;
import io.socket.client.Socket;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MesLivraisonsFragment extends Fragment {

    private static final String TAG = "LIVREUR_MSG";

    private RecyclerView recyclerView;
    private TextView     tvNomLivreur;
    private Button       btnDeconnexion;
    private Button       btnScannerQR;
    private Button       btnVoirRetours;
    private Button       btnVoirMessages;
    private TextView     tvBadge;

    private ApiService     api;
    private SessionManager session;
    private Socket         socket;
    private int            nbMessagesNonLus = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mes_livraisons,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView    = view.findViewById(R.id.recyclerView);
        tvNomLivreur    = view.findViewById(R.id.tvNomLivreur);
        btnDeconnexion  = view.findViewById(R.id.btnDeconnexion);
        btnScannerQR    = view.findViewById(R.id.btnScannerQR);
        btnVoirRetours  = view.findViewById(R.id.btnVoirRetours);
        btnVoirMessages = view.findViewById(R.id.btnVoirMessages);
        tvBadge         = view.findViewById(R.id.tvBadge);

        session = new SessionManager(requireContext());
        api     = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        tvNomLivreur.setText("Bonjour, " + session.getNom());

        // Déconnexion
        btnDeconnexion.setOnClickListener(v -> {
            if (socket != null) socket.disconnect();
            session.clearSession();
            startActivity(new Intent(requireActivity(),
                    LoginActivity.class));
            requireActivity().finish();
        });

        // Scanner QR
        btnScannerQR.setOnClickListener(v ->
                Navigation.findNavController(view)
                        .navigate(R.id.to_scanner_livreur));

        btnVoirRetours.setOnClickListener(v ->
            Navigation.findNavController(view)
                .navigate(R.id.to_mes_retours));

        // ✅ Voir messages → naviguer vers nouvelle page
        btnVoirMessages.setOnClickListener(v -> {
            // ✅ Cacher le badge immédiatement au clic
            nbMessagesNonLus = 0;
            tvBadge.setVisibility(View.GONE);
            // Naviguer vers la page messages
            Navigation.findNavController(view)
                    .navigate(R.id.to_messages_controleur);
        });

        // Charger livraisons
        chargerLivraisons(view);

        // Charger le badge depuis la source serveur
        chargerBadgeMessagesNonLus();

        // Connexion Socket.IO
        connecterSocket();
    }

    @Override
    public void onResume() {
        super.onResume();
        chargerBadgeMessagesNonLus();
    }

    private void chargerLivraisons(View view) {
        LivraisonAdapter adapter = new LivraisonAdapter(
                new ArrayList<>(),
                lv -> {
                    Bundle args = new Bundle();
                    args.putInt("nocde", lv.getNocde());
                    Navigation.findNavController(view)
                            .navigate(R.id.to_detail, args);
                }
        );
        adapter.setAfficherEtat(false);

        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        api.getMesLivraisons()
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Response<List<Livraison>> r) {
                        if (!isAdded() || getContext() == null) return;
                        if (r.isSuccessful() && r.body() != null) {
                            List<Livraison> livraisons = new ArrayList<>(r.body());
                            Collections.sort(livraisons, new Comparator<Livraison>() {
                                @Override
                                public int compare(Livraison a, Livraison b) {
                                    int city = a.getVilleclt().compareToIgnoreCase(b.getVilleclt());
                                    if (city != 0) return city;

                                    int postal = a.getCodePostal().compareToIgnoreCase(b.getCodePostal());
                                    if (postal != 0) return postal;

                                    int address = a.getAdrclt().compareToIgnoreCase(b.getAdrclt());
                                    if (address != 0) return address;

                                    return Integer.compare(a.getNocde(), b.getNocde());
                                }
                            });
                            adapter.updateData(livraisons);
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(),
                                "Erreur : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ✅ Badge piloté par la vérité serveur (messages non lus)
    private void chargerBadgeMessagesNonLus() {
        if (!isAdded() || getContext() == null) return;

        api.getUnreadConversationCount()
                .enqueue(new Callback<java.util.Map<String, Integer>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<java.util.Map<String, Integer>> call,
                            @NonNull Response<java.util.Map<String, Integer>> r) {

                        if (!isAdded() || getContext() == null) return;

                        if (r.isSuccessful() && r.body() != null) {
                            int unread = 0;
                            Integer bodyCount = r.body().get("unreadCount");
                            if (bodyCount != null && bodyCount > 0) {
                                unread = bodyCount;
                            }

                            if (unread > 0) {
                                nbMessagesNonLus = unread;
                                tvBadge.setText(unread > 99
                                        ? "99+" : String.valueOf(unread));
                                tvBadge.setVisibility(View.VISIBLE);
                            } else {
                                nbMessagesNonLus = 0;
                                tvBadge.setVisibility(View.GONE);
                            }
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<java.util.Map<String, Integer>> call,
                            @NonNull Throwable t) {
                        // Ignorer silencieusement
                    }
                });
    }

    private void incrementerBadge() {
        if (!isAdded() || tvBadge == null) return;
        nbMessagesNonLus++;
        tvBadge.setText(nbMessagesNonLus > 99
                ? "99+"
                : String.valueOf(nbMessagesNonLus));
        tvBadge.setVisibility(View.VISIBLE);
    }

    // ✅ Connexion Socket avec écoute globale ET privée
    private void connecterSocket() {
        try {
            String serverUrl = Constants.BASE_URL.replaceAll("/$", "");
            socket = IO.socket(serverUrl);
            socket.connect();

            socket.on(Socket.EVENT_CONNECT, args -> {
                Log.d(TAG, "Socket connecte");
                String userId = String.valueOf(session.getUserId());
                String userRoom = "user_" + userId;

                // Compatibilité backend: certains serveurs routent par id brut,
                // d'autres par room préfixée user_.
                socket.emit("join_room", userId);
                socket.emit("join_room", userRoom);

                Log.d(TAG, "Rooms rejointes: " + userId + " / " + userRoom);
            });

            // ✅ Écouter les messages globaux (broadcast)
            socket.on("receive_message", args -> {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        JSONObject data = (JSONObject) args[0];
                        String message = data.optString("message", "");

                        Log.d(TAG, "Message reçu du contrôleur (broadcast) : " + message);

                        incrementerBadge();

                        Toast.makeText(getContext(),
                                "Message de groupe : " + message,
                                Toast.LENGTH_LONG).show();

                    } catch (Exception e) {
                        Log.e(TAG, "Erreur socket receive_message : " + e.getMessage());
                    }
                });
            });

            // ✅ Écouter aussi les messages privés
            socket.on("receive_private_message", args -> {
                if (getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    try {
                        JSONObject data = (JSONObject) args[0];
                        String message = data.optString("message", "");

                        Log.d(TAG, "Message privé reçu : " + message);

                        incrementerBadge();

                        Toast.makeText(getContext(),
                                "Message privé du contrôleur : " + message,
                                Toast.LENGTH_LONG).show();

                    } catch (Exception e) {
                        Log.e(TAG, "Erreur socket receive_private_message : " + e.getMessage());
                    }
                });
            });

        } catch (Exception e) {
            Log.e(TAG, "Socket error : " + e.getMessage());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (socket != null) {
            socket.off("receive_message");
            socket.off("receive_private_message");
            socket.off(Socket.EVENT_CONNECT);
            socket.disconnect();
            socket = null;
        }
    }

    // ✅ Méthode publique pour réinitialiser le badge
    public void reinitialiserBadge() {
        if (!isAdded() || getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            nbMessagesNonLus = 0;
            if (tvBadge != null)
                tvBadge.setVisibility(View.GONE);
        });
    }
}