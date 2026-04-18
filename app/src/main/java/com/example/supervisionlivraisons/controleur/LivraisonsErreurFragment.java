package com.example.supervisionlivraisons.controleur;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.DashboardResponse;
import com.example.supervisionlivraisons.models.LivraisonErreur;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LivraisonsErreurFragment extends Fragment {

    private LinearLayout layoutErreurs;
    private ApiService api;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_livraisons_erreur, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutErreurs = view.findViewById(R.id.layoutErreurs);
        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);
        loadErreurs();
    }

    private void loadErreurs() {
        api.getDashboard().enqueue(new Callback<DashboardResponse>() {
            @Override
            public void onResponse(@NonNull Call<DashboardResponse> call,
                                   @NonNull Response<DashboardResponse> response) {
                if (!isAdded() || getContext() == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    afficherErreurs(response.body().getLivraisonsErreur());
                } else {
                    Toast.makeText(getContext(), "Erreur serveur", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<DashboardResponse> call,
                                  @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), "Erreur: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void afficherErreurs(List<LivraisonErreur> erreurs) {
        layoutErreurs.removeAllViews();

        if (erreurs == null || erreurs.isEmpty()) {
            TextView tvEmpty = new TextView(requireContext());
            tvEmpty.setText("Aucune livraison en erreur");
            tvEmpty.setTextSize(15f);
            layoutErreurs.addView(tvEmpty);
            return;
        }

        for (LivraisonErreur e : erreurs) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card_stat_red);
            card.setPadding(24, 20, 24, 20);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, 16);
            card.setLayoutParams(lp);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText("Commande #" + e.getNocde() + " - " + e.getNomClientComplet());
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextSize(18f);
            tvTitle.setTextColor(getResources().getColor(R.color.text_strong));

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText("Statut: " + e.getEtatliv() + " | Date: " + e.getDateliv());
            tvMeta.setTextSize(13f);
            tvMeta.setTextColor(getResources().getColor(R.color.semantic_red));

            TextView tvReason = new TextView(requireContext());
            tvReason.setText("Raison: " + e.getRaisonErreur());
            tvReason.setTextSize(14f);
            tvReason.setTextColor(getResources().getColor(R.color.text_muted));
            tvReason.setPadding(0, 10, 0, 0);

            card.addView(tvTitle);
            card.addView(tvMeta);
            card.addView(tvReason);
            layoutErreurs.addView(card);
        }
    }
}
