package com.example.supervisionlivraisons.controleur;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.example.supervisionlivraisons.models.LivraisonRetour;
import com.example.supervisionlivraisons.models.RetourRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RetoursEnAttenteFragment extends Fragment {

    private LinearLayout layoutRetoursAdmin;
    private ApiService api;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_retours_en_attente, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        layoutRetoursAdmin = view.findViewById(R.id.layoutRetoursAdmin);
        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);
        loadRetours();
    }

    private void loadRetours() {
        api.getRetoursEnAttente().enqueue(new Callback<DashboardResponse>() {
            @Override
            public void onResponse(@NonNull Call<DashboardResponse> call,
                                   @NonNull Response<DashboardResponse> response) {
                if (!isAdded() || getContext() == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    List<LivraisonRetour> retours = response.body().getRetoursEnAttente();
                    afficherRetours(retours);
                    marquerRetoursCommeVus(retours);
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

    private void afficherRetours(List<LivraisonRetour> retours) {
        layoutRetoursAdmin.removeAllViews();

        if (retours == null || retours.isEmpty()) {
            TextView tvEmpty = new TextView(requireContext());
            tvEmpty.setText("Aucun retour en attente de dépôt");
            tvEmpty.setTextSize(15f);
            tvEmpty.setTextColor(getResources().getColor(R.color.text_muted));
            layoutRetoursAdmin.addView(tvEmpty);
            return;
        }

        for (LivraisonRetour retour : retours) {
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
            tvTitle.setText("Commande #" + retour.getNocde() + " - " + retour.getNomClientComplet());
            tvTitle.setTextSize(18f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setTextColor(getResources().getColor(R.color.text_strong));

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText("Livreur: " + retour.getNompers() + " | Déclaré: " + retour.getRetourDateSignalement());
            tvMeta.setTextSize(13f);
            tvMeta.setTextColor(getResources().getColor(R.color.semantic_red));
            tvMeta.setPadding(0, 8, 0, 0);

            TextView tvReason = new TextView(requireContext());
            tvReason.setText("Motif: " + retour.getRetourMotif());
            tvReason.setTextSize(14f);
            tvReason.setTextColor(getResources().getColor(R.color.text_muted));
            tvReason.setPadding(0, 10, 0, 0);

            TextView tvComment = new TextView(requireContext());
            tvComment.setText(retour.getRetourCommentaire().isEmpty()
                    ? "Aucun commentaire additionnel"
                    : "Commentaire: " + retour.getRetourCommentaire());
            tvComment.setTextSize(13f);
            tvComment.setTextColor(getResources().getColor(R.color.text_muted));
            tvComment.setPadding(0, 6, 0, 0);

            TextView btnConfirmer = new TextView(requireContext());
            btnConfirmer.setText("Confirmer au dépôt");
            btnConfirmer.setTextColor(0xFFFFFFFF);
            btnConfirmer.setBackgroundColor(getResources().getColor(R.color.semantic_red));
            btnConfirmer.setPadding(24, 16, 24, 16);
            btnConfirmer.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            btnConfirmer.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            btnLp.setMargins(0, 14, 0, 0);
            btnConfirmer.setLayoutParams(btnLp);
            btnConfirmer.setClickable(true);
            btnConfirmer.setFocusable(true);
            btnConfirmer.setOnClickListener(v -> ouvrirConfirmation(retour));

            card.addView(tvTitle);
            card.addView(tvMeta);
            card.addView(tvReason);
            card.addView(tvComment);
            card.addView(btnConfirmer);
            layoutRetoursAdmin.addView(card);
        }
    }

    private void marquerRetoursCommeVus(List<LivraisonRetour> retours) {
        if (retours == null || retours.isEmpty()) {
            return;
        }

        List<Integer> nocdes = new ArrayList<>();
        for (LivraisonRetour retour : retours) {
            if (retour.isNewRetourToAdmin()) {
                nocdes.add(retour.getNocde());
            }
        }

        if (nocdes.isEmpty()) {
            return;
        }

        Map<String, List<Integer>> payload = new HashMap<>();
        payload.put("nocdes", nocdes);

        api.markAdminRetoursViewed(payload).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call,
                                   @NonNull Response<Map<String, Object>> response) {
                if (!isAdded()) {
                    return;
                }
                getParentFragmentManager().setFragmentResult(
                        "admin_notifications_changed",
                        new Bundle()
                );
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call,
                                  @NonNull Throwable t) {
                // Keep silent: return list is already visible.
            }
        });
    }

    private void ouvrirConfirmation(LivraisonRetour retour) {
        if (!isAdded() || getContext() == null) return;

        EditText input = new EditText(requireContext());
        input.setHint("Commentaire dépôt (optionnel)");
        input.setPadding(40, 24, 40, 12);

        new AlertDialog.Builder(requireContext())
                .setTitle("Confirmer le retour au dépôt")
                .setMessage("Commande #" + retour.getNocde() + "\nClient: " + retour.getNomClientComplet())
                .setView(input)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Confirmer", (dialog, which) -> {
                    String commentaire = input.getText().toString().trim();
                    api.validerRetourDepot(retour.getNocde(), new RetourRequest("Depot", commentaire))
                            .enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(@NonNull Call<Void> call,
                                                       @NonNull Response<Void> response) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(getContext(), "Retour confirmé au dépôt", Toast.LENGTH_SHORT).show();
                                        loadRetours();
                                    } else {
                                        Toast.makeText(getContext(), "Validation impossible", Toast.LENGTH_SHORT).show();
                                    }
                                }

                                @Override
                                public void onFailure(@NonNull Call<Void> call,
                                                      @NonNull Throwable t) {
                                    if (!isAdded() || getContext() == null) return;
                                    Toast.makeText(getContext(), "Erreur: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .show();
    }
}