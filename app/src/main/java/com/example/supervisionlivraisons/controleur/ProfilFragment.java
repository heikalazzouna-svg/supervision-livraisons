package com.example.supervisionlivraisons.controleur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.auth.LoginActivity;
import com.example.supervisionlivraisons.models.DashboardResponse;
import com.example.supervisionlivraisons.models.StatLivreur;
import com.example.supervisionlivraisons.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfilFragment extends Fragment {

    private TextView tvInitiales;
    private TextView tvNomComplet;
    private TextView tvRole;
    private TextView tvTotalLivraisons;
    private TextView tvTerminees;
    private TextView tvEnCours;
    private TextView tvEmail;
    private TextView tvTelephone;
    private TextView tvMembreDepuis;
    private View     btnDeconnexion;

    private SessionManager session;
    private ApiService     api;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profil,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvInitiales       = view.findViewById(R.id.tvInitiales);
        tvNomComplet      = view.findViewById(R.id.tvNomComplet);
        tvRole            = view.findViewById(R.id.tvRole);
        tvTotalLivraisons = view.findViewById(R.id.tvTotalLivraisons);
        tvTerminees       = view.findViewById(R.id.tvTerminees);
        tvEnCours         = view.findViewById(R.id.tvEnCours);
        tvEmail           = view.findViewById(R.id.tvEmail);
        tvTelephone       = view.findViewById(R.id.tvTelephone);
        tvMembreDepuis    = view.findViewById(R.id.tvMembreDepuis);
        btnDeconnexion    = view.findViewById(R.id.btnDeconnexion);

        session = new SessionManager(requireContext());
        api     = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        // Remplir les informations
        String nom = session.getNom() != null
                ? session.getNom() : "Utilisateur";
        String role = session.getRole() != null
                ? session.getRole() : "Utilisateur";

        // ✅ Générer les initiales
        String initiales = genererInitiales(nom);
        tvInitiales.setText(initiales);
        tvNomComplet.setText(nom);
        tvRole.setText(role);

        // ✅ Email depuis session
        String email = session.getEmail() != null
                ? session.getEmail() : "Non renseigné";
        tvEmail.setText(email);
        tvTelephone.setText("Non renseigné");
        tvMembreDepuis.setText("2026");

        // Charger les stats
        chargerStats();

        // Bouton déconnexion
        btnDeconnexion.setOnClickListener(v -> {
            session.clearSession();
            startActivity(new Intent(requireActivity(),
                    LoginActivity.class));
            requireActivity().finish();
        });
    }

    private String genererInitiales(String nom) {
        if (nom == null || nom.isEmpty()) return "??";
        String[] parts = nom.trim().split(" ");
        if (parts.length >= 2) {
            return String.valueOf(parts[0].charAt(0)).toUpperCase()
                    + String.valueOf(parts[1].charAt(0)).toUpperCase();
        }
        return nom.length() >= 2
                ? nom.substring(0, 2).toUpperCase()
                : nom.toUpperCase();
    }

    private void chargerStats() {
        api.getDashboard().enqueue(new Callback<DashboardResponse>() {

            @Override
            public void onResponse(
                    @NonNull Call<DashboardResponse> call,
                    @NonNull Response<DashboardResponse> r) {

                if (!isAdded() || getContext() == null) return;

                if (r.isSuccessful() && r.body() != null) {
                    int total    = 0;
                    int termines = 0;
                    int enCours  = 0;

                    if (r.body().getParLivreur() != null) {
                        for (StatLivreur s :
                                r.body().getParLivreur()) {
                            total += s.getTotal();
                            if ("Livré".equals(s.getEtatliv()))
                                termines += s.getTotal();
                            if ("En cours".equals(s.getEtatliv()))
                                enCours += s.getTotal();
                        }
                    }

                    tvTotalLivraisons.setText(
                            String.valueOf(total));
                    tvTerminees.setText(
                            String.valueOf(termines));
                    tvEnCours.setText(
                            String.valueOf(enCours));
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<DashboardResponse> call,
                    @NonNull Throwable t) {
                tvTotalLivraisons.setText("—");
                tvTerminees.setText("—");
                tvEnCours.setText("—");
            }
        });
    }
}