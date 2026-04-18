package com.example.supervisionlivraisons.controleur;

import android.app.DatePickerDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.adapter.LivraisonAdapter;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.DashboardResponse;
import com.example.supervisionlivraisons.models.Livraison;
import com.example.supervisionlivraisons.models.StatLivreur;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RechercheFragment extends Fragment {

    private Button   btnChoisirDate, btnRechercher, btnReset;
    private EditText etLivreur;
        private TextView tvDateChoisie, tvResultatCount, tvEquipeMeta;
    private RecyclerView     recyclerView;
        private LinearLayout layoutEquipeCards;
    private LivraisonAdapter adapter;
    private ApiService       api;
    private String           dateSelectionnee = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_recherche,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnChoisirDate  = view.findViewById(R.id.btnChoisirDate);
        btnRechercher   = view.findViewById(R.id.btnRechercher);
        btnReset        = view.findViewById(R.id.btnReset);
        etLivreur       = view.findViewById(R.id.etLivreur);
        tvDateChoisie   = view.findViewById(R.id.tvDateChoisie);
        tvResultatCount = view.findViewById(R.id.tvResultatCount);
        tvEquipeMeta    = view.findViewById(R.id.tvEquipeMeta);
        layoutEquipeCards = view.findViewById(R.id.layoutEquipeCards);
        recyclerView    = view.findViewById(R.id.recyclerView);

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        adapter = new LivraisonAdapter(new ArrayList<>(), lv -> {});
        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        recyclerView.setNestedScrollingEnabled(true);
        recyclerView.setAdapter(adapter);

        chargerEquipeAdmin();

        // ✅ Bouton choisir date avec DatePicker
        btnChoisirDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            DatePickerDialog picker = new DatePickerDialog(
                    requireContext(),
                    (datePicker, year, month, day) -> {
                        // Format YYYY-MM-DD
                        dateSelectionnee = String.format(
                                "%04d-%02d-%02d", year, month + 1, day);
                        tvDateChoisie.setText(
                                "Date sélectionnée : " + dateSelectionnee);
                        tvDateChoisie.setVisibility(View.VISIBLE);
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            );
            picker.show();
        });

        // Bouton Rechercher
        btnRechercher.setOnClickListener(v -> {
            String livreur = etLivreur.getText().toString().trim();

            if (dateSelectionnee == null && livreur.isEmpty()) {
                Toast.makeText(getContext(),
                        "Choisir une date ou entrer un nom de livreur",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            rechercher(
                    dateSelectionnee,
                    livreur.isEmpty() ? null : livreur
            );
        });

        // Bouton Reset
        btnReset.setOnClickListener(v -> {
            dateSelectionnee = null;
            etLivreur.setText("");
            tvDateChoisie.setVisibility(View.GONE);
            tvResultatCount.setVisibility(View.GONE);
            adapter.updateData(new ArrayList<>());
            Toast.makeText(getContext(),
                    "Recherche réinitialisée",
                    Toast.LENGTH_SHORT).show();
        });
    }

        private void chargerEquipeAdmin() {
                api.getDashboard().enqueue(new Callback<DashboardResponse>() {
                        @Override
                        public void onResponse(@NonNull Call<DashboardResponse> call,
                                                                   @NonNull Response<DashboardResponse> response) {
                                if (!isAdded() || getContext() == null) return;

                                if (response.isSuccessful() && response.body() != null) {
                                        afficherEquipeCards(response.body().getParLivreur());
                                } else {
                                        tvEquipeMeta.setText("Equipe indisponible");
                                }
                        }

                        @Override
                        public void onFailure(@NonNull Call<DashboardResponse> call,
                                                                  @NonNull Throwable t) {
                                if (!isAdded() || getContext() == null) return;
                                tvEquipeMeta.setText("Erreur equipe");
                        }
                });
        }

        private void afficherEquipeCards(List<StatLivreur> stats) {
                layoutEquipeCards.removeAllViews();
                if (stats == null || stats.isEmpty()) {
                        tvEquipeMeta.setText("0 livreur");
                        TextView tvEmpty = new TextView(requireContext());
                        tvEmpty.setText("Aucun livreur disponible");
                        tvEmpty.setTextColor(color(R.color.text_muted));
                        layoutEquipeCards.addView(tvEmpty);
                        return;
                }

                Map<String, TeamStats> grouped = new HashMap<>();
                for (StatLivreur s : stats) {
                        String nom = s.getNompers() == null ? "Livreur" : s.getNompers();
                        TeamStats item = grouped.containsKey(nom) ? grouped.get(nom) : new TeamStats();
                        String etat = s.getEtatliv() == null ? "" : s.getEtatliv();

                        if ("Livré".equals(etat)) {
                                item.livrees += s.getTotal();
                        } else if ("En cours".equals(etat)) {
                                item.enCours += s.getTotal();
                        }
                        item.total += s.getTotal();
                        grouped.put(nom, item);
                }

                int online = 0;
                for (Map.Entry<String, TeamStats> e : grouped.entrySet()) {
                        TeamStats item = e.getValue();
                        boolean isOnline = item.enCours > 0;
                        if (isOnline) online++;
                        layoutEquipeCards.addView(creerCarteLivreur(e.getKey(), item, isOnline));
                }

                tvEquipeMeta.setText(grouped.size() + " livreurs - " + online + " en ligne");
        }

        private CardView creerCarteLivreur(String nom, TeamStats stats, boolean isOnline) {
                CardView card = new CardView(requireContext());
                card.setRadius(dp(14));
                card.setCardElevation(dp(2));
                card.setUseCompatPadding(true);
                card.setCardBackgroundColor(color(R.color.surface_card));
                LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                );
                cardLp.bottomMargin = dp(12);
                card.setLayoutParams(cardLp);

                LinearLayout content = new LinearLayout(requireContext());
                content.setOrientation(LinearLayout.VERTICAL);
                content.setPadding(dp(14), dp(14), dp(14), dp(12));

                LinearLayout topRow = new LinearLayout(requireContext());
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

                LinearLayout avatarWrap = new LinearLayout(requireContext());
                avatarWrap.setOrientation(LinearLayout.HORIZONTAL);
                avatarWrap.setGravity(android.view.Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams avatarWrapLp = new LinearLayout.LayoutParams(0,
                                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                avatarWrap.setLayoutParams(avatarWrapLp);

                TextView avatar = new TextView(requireContext());
                LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(44), dp(44));
                avatar.setLayoutParams(avLp);
                avatar.setText(initiales(nom));
                avatar.setGravity(android.view.Gravity.CENTER);
                avatar.setTypeface(null, Typeface.BOLD);
                avatar.setTextColor(color(R.color.semantic_blue));
                avatar.setBackground(cercleBackground(isOnline
                                ? color(R.color.surface_green_soft)
                                : color(R.color.surface_blue_soft)));

                LinearLayout nameCol = new LinearLayout(requireContext());
                nameCol.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams nameColLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                );
                nameColLp.leftMargin = dp(10);
                nameCol.setLayoutParams(nameColLp);

                TextView tvNom = new TextView(requireContext());
                tvNom.setText(nom);
                tvNom.setTextSize(18f);
                tvNom.setTypeface(null, Typeface.BOLD);
                tvNom.setTextColor(color(R.color.text_strong));

                TextView tvStatus = new TextView(requireContext());
                tvStatus.setText(isOnline ? "En ligne" : "Hors ligne");
                tvStatus.setTextSize(12f);
                tvStatus.setTextColor(isOnline ? color(R.color.semantic_green) : color(R.color.text_subtle));

                nameCol.addView(tvNom);
                nameCol.addView(tvStatus);

                avatarWrap.addView(avatar);
                avatarWrap.addView(nameCol);

                TextView btnCall = new TextView(requireContext());
                LinearLayout.LayoutParams callLp = new LinearLayout.LayoutParams(dp(36), dp(36));
                btnCall.setLayoutParams(callLp);
                btnCall.setGravity(android.view.Gravity.CENTER);
                btnCall.setText("C");
                btnCall.setTypeface(null, Typeface.BOLD);
                btnCall.setTextColor(color(R.color.semantic_blue));
                btnCall.setBackground(cercleBackground(color(R.color.surface_blue_soft)));

                topRow.addView(avatarWrap);
                topRow.addView(btnCall);
                content.addView(topRow);

                View divider1 = new View(requireContext());
                LinearLayout.LayoutParams d1 = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
                d1.topMargin = dp(10);
                d1.bottomMargin = dp(10);
                divider1.setLayoutParams(d1);
                divider1.setBackgroundColor(color(R.color.border_soft));
                content.addView(divider1);

                LinearLayout metrics = new LinearLayout(requireContext());
                metrics.setOrientation(LinearLayout.HORIZONTAL);
                metrics.addView(metricCol("Total", stats.total, color(R.color.text_strong)));
                metrics.addView(metricCol("Livrees", stats.livrees, color(R.color.semantic_green)));
                metrics.addView(metricCol("En cours", stats.enCours, color(R.color.semantic_blue)));
                content.addView(metrics);

                TextView phone = new TextView(requireContext());
                LinearLayout.LayoutParams phoneLp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                );
                phoneLp.topMargin = dp(10);
                phone.setLayoutParams(phoneLp);
                phone.setGravity(android.view.Gravity.CENTER);
                phone.setTextColor(color(R.color.text_muted));
                phone.setTextSize(12f);
                phone.setText(genererNumero(nom));
                content.addView(phone);

                card.addView(content);
                return card;
        }

        private LinearLayout metricCol(String label, int value, int valueColor) {
                LinearLayout col = new LinearLayout(requireContext());
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(android.view.Gravity.CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1f
                );
                col.setLayoutParams(lp);

                TextView tvValue = new TextView(requireContext());
                tvValue.setText(String.valueOf(value));
                tvValue.setTextSize(24f);
                tvValue.setTypeface(null, Typeface.BOLD);
                tvValue.setTextColor(valueColor);

                TextView tvLabel = new TextView(requireContext());
                tvLabel.setText(label);
                tvLabel.setTextSize(12f);
                tvLabel.setTextColor(color(R.color.text_muted));

                col.addView(tvValue);
                col.addView(tvLabel);
                return col;
        }

        private String initiales(String nom) {
                String[] parts = nom.trim().split("\\s+");
                if (parts.length == 0) return "L";
                if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
                return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        }

        private String genererNumero(String nom) {
                int seed = Math.abs(nom.hashCode());
                int a = 20 + (seed % 70);
                int b = 10 + ((seed / 10) % 80);
                int c = 10 + ((seed / 100) % 80);
                int d = 10 + ((seed / 1000) % 80);
                return String.format("+33 6 %02d %02d %02d %02d", a, b, c, d);
        }

        private GradientDrawable cercleBackground(int color) {
                GradientDrawable drawable = new GradientDrawable();
                drawable.setShape(GradientDrawable.OVAL);
                drawable.setColor(color);
                return drawable;
        }

        private int color(int colorRes) {
                return ContextCompat.getColor(requireContext(), colorRes);
        }

        private int dp(int value) {
                float density = getResources().getDisplayMetrics().density;
                return Math.round(value * density);
        }

        private static class TeamStats {
                int total;
                int livrees;
                int enCours;
        }

    private void rechercher(String date, String livreur) {
        tvResultatCount.setText("Recherche en cours...");
        tvResultatCount.setVisibility(View.VISIBLE);

        api.searchLivraisons(date, livreur)
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(@NonNull Call<List<Livraison>> call,
                                           @NonNull Response<List<Livraison>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Livraison> results = response.body();

                            if (results.isEmpty()) {
                                tvResultatCount.setText(
                                        "Aucun résultat trouvé");
                                tvResultatCount.setTextColor(
                                        android.graphics.Color.parseColor("#C0392B"));
                            } else {
                                tvResultatCount.setText(
                                        results.size() + " livraison(s) trouvée(s)");
                                tvResultatCount.setTextColor(
                                        android.graphics.Color.parseColor("#1F8A70"));
                            }
                            adapter.updateData(results);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Livraison>> call,
                                          @NonNull Throwable t) {
                        tvResultatCount.setText("Erreur : " + t.getMessage());
                        tvResultatCount.setTextColor(
                                android.graphics.Color.parseColor("#C0392B"));
                    }
                });
    }
}