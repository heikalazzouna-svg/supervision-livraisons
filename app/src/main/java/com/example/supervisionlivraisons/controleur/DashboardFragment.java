package com.example.supervisionlivraisons.controleur;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.ColorRes;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.DashboardResponse;
import com.example.supervisionlivraisons.models.LivraisonErreur;
import com.example.supervisionlivraisons.models.LivraisonRetour;
import com.example.supervisionlivraisons.models.RetourRequest;
import com.example.supervisionlivraisons.models.StatClient;
import com.example.supervisionlivraisons.models.StatLivreur;
import com.example.supervisionlivraisons.utils.SessionManager;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardFragment extends Fragment {

    private int colorBlue;
    private int colorGreen;
    private int colorOrange;
    private int colorRed;
    private int colorTextPrimary;
    private int colorTextMuted;
    private int colorTextLight;

    private TextView tvWelcome;
    private TextView tvDate;
    private TextView tvTotal;
    private TextView tvEnCours;
    private TextView tvLivrees;
    private TextView tvProblemes;

    private LinearLayout layoutParLivreur;
    private LinearLayout layoutParClient;
    private LinearLayout layoutEquipe;
    private LinearLayout layoutLivraisonsErreur;
    private LinearLayout layoutRetoursEnAttente;

    private LinearLayout cardProfil;
    private TextView btnVoirTout;
    private TextView btnVoirRetours;
    private ApiService api;
    private SessionManager session;
    private OnBackPressedCallback backPressedCallback;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isAdded()) {
                    return;
                }

                NavController navController = NavHostFragment.findNavController(DashboardFragment.this);

                // Equivalent to canGoBack(): pop only if a previous entry exists.
                if (navController.getPreviousBackStackEntry() != null) {
                    navController.popBackStack();
                    return;
                }

                // Consume the event to prevent Android from closing the app.
            }
        };

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(this, backPressedCallback);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvWelcome = view.findViewById(R.id.tvWelcome);
        tvDate = view.findViewById(R.id.tvDate);
        tvTotal = view.findViewById(R.id.tvTotal);
        tvEnCours = view.findViewById(R.id.tvEnCours);
        tvLivrees = view.findViewById(R.id.tvLivrees);
        tvProblemes = view.findViewById(R.id.tvProblemes);
        layoutParLivreur = view.findViewById(R.id.layoutParLivreur);
        layoutParClient = view.findViewById(R.id.layoutParClient);
        layoutEquipe = view.findViewById(R.id.layoutEquipe);
        layoutLivraisonsErreur = view.findViewById(R.id.layoutLivraisonsErreur);
        layoutRetoursEnAttente = view.findViewById(R.id.layoutRetoursEnAttente);

        btnVoirTout = view.findViewById(R.id.btnVoirTout);
        btnVoirRetours = view.findViewById(R.id.btnVoirRetours);
        cardProfil = view.findViewById(R.id.cardProfil);

        session = new SessionManager(requireContext());
        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);

        colorBlue = color(R.color.semantic_blue);
        colorGreen = color(R.color.semantic_green);
        colorOrange = color(R.color.semantic_orange);
        colorRed = color(R.color.semantic_red);
        colorTextPrimary = color(R.color.text_strong);
        colorTextMuted = color(R.color.text_muted);
        colorTextLight = color(R.color.text_subtle);

        String nom = session.getNom() != null ? "Bonjour, " + session.getNom() : "Bonjour";
        tvWelcome.setText(nom);

        SimpleDateFormat sdf = new SimpleDateFormat("EEEE dd MMMM yyyy", Locale.FRENCH);
        tvDate.setText(sdf.format(new Date()));

        if (cardProfil != null) {
            cardProfil.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.statistiquesFragment));
        }

        if (btnVoirTout != null) {
            btnVoirTout.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.livraisonsErreurFragment));
        }

        if (btnVoirRetours != null) {
            btnVoirRetours.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.retoursEnAttenteFragment));
        }

        loadDashboard();
        afficherEquipe();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboard();
    }

    @Override
    public void onDestroy() {
        if (backPressedCallback != null) {
            backPressedCallback.remove();
            backPressedCallback = null;
        }
        super.onDestroy();
    }

    private void loadDashboard() {
        api.getDashboard().enqueue(new Callback<DashboardResponse>() {
            @Override
            public void onResponse(@NonNull Call<DashboardResponse> call, @NonNull Response<DashboardResponse> response) {
                if (!isAdded() || getContext() == null) {
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    List<CompactStatRow> parLivreur = aggregateLivreurRows(response.body().getParLivreur());
                    List<CompactStatRow> parClient = aggregateClientRows(response.body().getParClient());

                    int total = 0;
                    int enCours = 0;
                    int livrees = 0;
                    int problemes = 0;
                    for (CompactStatRow row : parLivreur) {
                        total += row.livre + row.enCours + row.nonLivre;
                        livrees += row.livre;
                        enCours += row.enCours;
                        problemes += row.nonLivre;
                    }

                    tvTotal.setText(String.valueOf(total));
                    tvEnCours.setText(String.valueOf(enCours));
                    tvLivrees.setText(String.valueOf(livrees));
                    tvProblemes.setText(String.valueOf(problemes));

                    afficherStatsLivreur(parLivreur);
                    afficherStatsClient(parClient);
                    afficherLivraisonsErreur(response.body().getLivraisonsErreur());
                    afficherRetoursEnAttente(response.body().getRetoursEnAttente());
                }
            }

            @Override
            public void onFailure(@NonNull Call<DashboardResponse> call, @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Toast.makeText(getContext(), "Erreur : " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void afficherEquipe() {
        if (!isAdded() || getContext() == null) {
            return;
        }

        layoutEquipe.removeAllViews();

        String[] noms = {"Admin", "Mohamed", "Ahmed"};
        String[] initials = {"A", "M", "Ah"};
        int[] couleurs = {colorBlue, colorGreen, colorOrange};

        for (int i = 0; i < noms.length; i++) {
            LinearLayout item = new LinearLayout(getContext());
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, dp(16), 0);
            item.setLayoutParams(lp);

            FrameLayout avatarWrap = new FrameLayout(getContext());
            LinearLayout.LayoutParams avatarWrapLp = new LinearLayout.LayoutParams(dp(56), dp(56));
            avatarWrap.setLayoutParams(avatarWrapLp);

            TextView avatar = new TextView(getContext());
            FrameLayout.LayoutParams avatarLp = new FrameLayout.LayoutParams(dp(52), dp(52));
            avatarLp.gravity = Gravity.CENTER;
            avatar.setLayoutParams(avatarLp);
            avatar.setGravity(Gravity.CENTER);
            avatar.setText(initials[i]);
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(15f);
            avatar.setTypeface(null, Typeface.BOLD);
            avatar.setBackground(creerAvatarCircle(couleurs[i]));

            View dotOnline = new View(getContext());
            FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(dp(14), dp(14));
            dotLp.gravity = Gravity.END | Gravity.BOTTOM;
            dotLp.setMargins(0, 0, dp(2), dp(3));
            dotOnline.setLayoutParams(dotLp);
            dotOnline.setBackground(creerDotOnline());

            avatarWrap.addView(avatar);
            avatarWrap.addView(dotOnline);

            TextView tvNom = new TextView(getContext());
            tvNom.setText(noms[i]);
            tvNom.setTextSize(12f);
            tvNom.setTextColor(colorTextMuted);
            tvNom.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams nomLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            nomLp.setMargins(0, dp(8), 0, 0);
            tvNom.setLayoutParams(nomLp);

            item.addView(avatarWrap);
            item.addView(tvNom);

            layoutEquipe.addView(item);
        }
    }

    private void afficherLivraisonsErreur(List<LivraisonErreur> livraisonsErreur) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        layoutLivraisonsErreur.removeAllViews();

        if (livraisonsErreur == null || livraisonsErreur.isEmpty()) {
            TextView tvVide = new TextView(getContext());
            tvVide.setText("Aucune livraison en erreur");
            tvVide.setTextColor(colorTextLight);
            tvVide.setTextSize(13f);
            layoutLivraisonsErreur.addView(tvVide);
            return;
        }

        for (LivraisonErreur livraisonErreur : livraisonsErreur) {

            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundColor(color(R.color.surface_red_soft));
            card.setElevation(dp(2));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardLp.setMargins(0, 0, 0, dp(12));
            card.setLayoutParams(cardLp);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
                card.setClickable(true);
                card.setFocusable(true);

            View barre = new View(getContext());
            LinearLayout.LayoutParams barreLp = new LinearLayout.LayoutParams(dp(4), dp(40));
            barreLp.setMargins(0, 0, dp(12), 0);
            barre.setLayoutParams(barreLp);
            barre.setBackgroundColor(colorRed);

            LinearLayout textCol = new LinearLayout(getContext());
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            textCol.setLayoutParams(textLp);

            TextView tvNom = new TextView(getContext());
                tvNom.setText("Commande #" + livraisonErreur.getNocde()
                    + " - " + livraisonErreur.getNomClientComplet());
            tvNom.setTextSize(14f);
            tvNom.setTypeface(null, Typeface.BOLD);
            tvNom.setTextColor(colorTextPrimary);

            TextView tvEtat = new TextView(getContext());
                tvEtat.setText(livraisonErreur.getEtatliv() + " | "
                    + livraisonErreur.getDateliv()
                    + " | Livreur: " + livraisonErreur.getNompers());
            tvEtat.setTextSize(12f);
            tvEtat.setTextColor(colorRed);

            textCol.addView(tvNom);
            textCol.addView(tvEtat);

            card.addView(barre);
            card.addView(textCol);
                layoutLivraisonsErreur.addView(card);

                card.setOnClickListener(v -> {
                String detail = "Commande: #" + livraisonErreur.getNocde()
                    + "\nClient: " + livraisonErreur.getNomClientComplet()
                    + "\nLivreur: " + livraisonErreur.getNompers()
                    + "\nDate: " + livraisonErreur.getDateliv()
                    + "\nStatut: " + livraisonErreur.getEtatliv()
                    + "\n\nRaison de l'erreur:\n"
                    + livraisonErreur.getRaisonErreur();

                new AlertDialog.Builder(requireContext())
                    .setTitle("Detail livraison en erreur")
                    .setMessage(detail)
                    .setPositiveButton("Fermer", null)
                    .show();
                });
        }
    }

    private void afficherRetoursEnAttente(List<LivraisonRetour> retours) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        layoutRetoursEnAttente.removeAllViews();

        if (retours == null || retours.isEmpty()) {
            TextView tvVide = new TextView(getContext());
            tvVide.setText("Aucun retour en attente");
            tvVide.setTextColor(colorTextLight);
            tvVide.setTextSize(13f);
            layoutRetoursEnAttente.addView(tvVide);
            return;
        }

        for (LivraisonRetour retour : retours) {
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundColor(color(R.color.surface_red_soft));
            card.setElevation(dp(2));

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardLp.setMargins(0, 0, 0, dp(12));
            card.setLayoutParams(cardLp);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setClickable(true);
            card.setFocusable(true);

            View barre = new View(getContext());
            LinearLayout.LayoutParams barreLp = new LinearLayout.LayoutParams(dp(4), dp(40));
            barreLp.setMargins(0, 0, dp(12), 0);
            barre.setLayoutParams(barreLp);
            barre.setBackgroundColor(colorOrange);

            LinearLayout textCol = new LinearLayout(getContext());
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            textCol.setLayoutParams(textLp);

            TextView tvTitre = new TextView(getContext());
            tvTitre.setText("Cde #" + retour.getNocde() + " - " + retour.getNomClientComplet());
            tvTitre.setTextSize(14f);
            tvTitre.setTypeface(null, Typeface.BOLD);
            tvTitre.setTextColor(colorTextPrimary);

            TextView tvMeta = new TextView(getContext());
                String detailDate = retour.getRetourDateSignalement().isEmpty()
                    ? retour.getDateliv()
                    : retour.getRetourDateSignalement();
                tvMeta.setText("Livreur: " + retour.getNompers() + " | " + detailDate);
            tvMeta.setTextSize(12f);
            tvMeta.setTextColor(colorOrange);

            textCol.addView(tvTitre);
            textCol.addView(tvMeta);
            card.addView(barre);
            card.addView(textCol);
            layoutRetoursEnAttente.addView(card);

            card.setOnClickListener(v -> ouvrirDialogRetourAdmin(retour));
        }
    }

    private void ouvrirDialogRetourAdmin(LivraisonRetour retour) {
        if (!isAdded() || getContext() == null) return;

        String detail = "Commande: #" + retour.getNocde()
                + "\nClient: " + retour.getNomClientComplet()
                + "\nLivreur: " + retour.getNompers()
                + "\nDate: " + retour.getDateliv()
                + "\nStatut: " + retour.getEtatliv()
            + "\n\nMotif retour:\n" + retour.getRetourMotif()
            + (retour.getRetourCommentaire().isEmpty()
            ? ""
            : "\n\nCommentaire:\n" + retour.getRetourCommentaire());

        new AlertDialog.Builder(requireContext())
                .setTitle("Retour en attente depot")
                .setMessage(detail)
                .setNegativeButton("Fermer", null)
                .setPositiveButton("Confirmer depot", (d, w) ->
                        confirmerRetourDepot(retour.getNocde()))
                .show();
    }

    private void confirmerRetourDepot(int nocde) {
        api.validerRetourDepot(nocde,
                new RetourRequest("Depot", "Validation admin"))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call,
                                           @NonNull Response<Void> response) {
                        if (!isAdded() || getContext() == null) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(),
                                    "Retour confirme au depot",
                                    Toast.LENGTH_SHORT).show();
                            loadDashboard();
                        } else {
                            Toast.makeText(getContext(),
                                    "Validation depot impossible",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call,
                                          @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(),
                                "Erreur: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void afficherStatsLivreur(List<CompactStatRow> rows) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        layoutParLivreur.removeAllViews();
        if (rows == null || rows.isEmpty()) {
            return;
        }

        layoutParLivreur.addView(createCompactStatsTable("Livreur", rows));
    }

    private void afficherStatsClient(List<CompactStatRow> rows) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        layoutParClient.removeAllViews();
        if (rows == null || rows.isEmpty()) {
            return;
        }

        layoutParClient.addView(createCompactStatsTable("Client", rows));
    }

    private List<CompactStatRow> aggregateLivreurRows(List<StatLivreur> stats) {
        List<CompactStatRow> rows = new java.util.ArrayList<>();
        if (stats == null || stats.isEmpty()) {
            return rows;
        }

        Map<String, int[]> grouped = new java.util.LinkedHashMap<>();
        for (StatLivreur s : stats) {
            String nom = s.getNompers() != null ? s.getNompers() : "Inconnu";
            int[] counters = grouped.computeIfAbsent(nom, key -> new int[]{0, 0, 0});
            incrementByEtat(counters, s.getEtatliv(), s.getTotal());
        }

        for (Map.Entry<String, int[]> entry : grouped.entrySet()) {
            int[] values = entry.getValue();
            rows.add(new CompactStatRow(entry.getKey(), values[0], values[1], values[2]));
        }

        return rows;
    }

    private List<CompactStatRow> aggregateClientRows(List<StatClient> stats) {
        List<CompactStatRow> rows = new java.util.ArrayList<>();
        if (stats == null || stats.isEmpty()) {
            return rows;
        }

        Map<String, int[]> grouped = new java.util.LinkedHashMap<>();
        for (StatClient s : stats) {
            String nom = s.getNomclt() != null ? s.getNomclt() : "Inconnu";
            int[] counters = grouped.computeIfAbsent(nom, key -> new int[]{0, 0, 0});
            incrementByEtat(counters, s.getEtatliv(), s.getTotal());
        }

        for (Map.Entry<String, int[]> entry : grouped.entrySet()) {
            int[] values = entry.getValue();
            rows.add(new CompactStatRow(entry.getKey(), values[0], values[1], values[2]));
        }

        return rows;
    }

    private void incrementByEtat(int[] counters, String etat, int total) {
        String normalized = normalizeEtat(etat);
        if (normalized.equals("livre") || normalized.equals("livree") || normalized.equals("livré")) {
            counters[0] += total;
            return;
        }
        if (normalized.equals("en cours")) {
            counters[1] += total;
            return;
        }
        counters[2] += total;
    }

    private LinearLayout createCompactStatsTable(String firstColumnLabel, List<CompactStatRow> rows) {
        LinearLayout table = new LinearLayout(getContext());
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackgroundColor(Color.WHITE);
        table.setPadding(dp(10), dp(8), dp(10), dp(8));

        table.addView(createHeaderRow(firstColumnLabel));
        table.addView(createHorizontalDivider());

        int totalLivre = 0;
        int totalEnCours = 0;
        int totalNonLivre = 0;

        for (int i = 0; i < rows.size(); i++) {
            CompactStatRow row = rows.get(i);
            totalLivre += row.livre;
            totalEnCours += row.enCours;
            totalNonLivre += row.nonLivre;

            table.addView(createDataRow(row.label, row.livre, row.enCours, row.nonLivre, false));
            if (i < rows.size() - 1) {
                table.addView(createHorizontalDivider());
            }
        }

        table.addView(createHorizontalDivider());
        table.addView(createDataRow("Total", totalLivre, totalEnCours, totalNonLivre, true));
        return table;
    }

    private LinearLayout createHeaderRow(String firstColumnLabel) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        row.addView(createHeaderCell(firstColumnLabel, 2f, Gravity.START));
        row.addView(createHeaderCell("● Livré", 1f, Gravity.CENTER));
        row.addView(createHeaderCell("● En cours", 1f, Gravity.CENTER));
        row.addView(createHeaderCell("● Non livré", 1f, Gravity.CENTER));

        ((TextView) row.getChildAt(1)).setTextColor(colorGreen);
        ((TextView) row.getChildAt(2)).setTextColor(colorBlue);
        ((TextView) row.getChildAt(3)).setTextColor(colorRed);

        return row;
    }

    private TextView createHeaderCell(String text, float weight, int gravity) {
        TextView tv = new TextView(getContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        tv.setLayoutParams(lp);
        tv.setText(text);
        tv.setTextSize(11f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(colorTextMuted);
        tv.setGravity(gravity);
        return tv;
    }

    private LinearLayout createDataRow(String label, int livre, int enCours, int nonLivre, boolean isTotal) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView tvLabel = new TextView(getContext());
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f));
        tvLabel.setText(label);
        tvLabel.setTextSize(12f);
        tvLabel.setTextColor(colorTextPrimary);
        tvLabel.setTypeface(null, isTotal ? Typeface.BOLD : Typeface.NORMAL);
        row.addView(tvLabel);

        row.addView(createDotValueCell(livre, colorGreen, isTotal));
        row.addView(createDotValueCell(enCours, colorBlue, isTotal));
        row.addView(createDotValueCell(nonLivre, colorRed, isTotal));
        return row;
    }

    private LinearLayout createDotValueCell(int value, int dotColor, boolean isTotal) {
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(LinearLayout.HORIZONTAL);
        cell.setGravity(Gravity.CENTER);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        View dot = new View(getContext());
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        dotLp.setMargins(0, 0, dp(4), 0);
        dot.setLayoutParams(dotLp);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(dotColor);
        dot.setBackground(dotBg);

        TextView tvValue = new TextView(getContext());
        tvValue.setText(String.valueOf(value));
        tvValue.setTextSize(12f);
        tvValue.setTextColor(colorTextPrimary);
        tvValue.setTypeface(null, isTotal ? Typeface.BOLD : Typeface.NORMAL);

        cell.addView(dot);
        cell.addView(tvValue);
        return cell;
    }

    private View createHorizontalDivider() {
        View divider = new View(getContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        ));
        divider.setBackgroundColor(color(R.color.border_soft));
        return divider;
    }

    private static class CompactStatRow {
        final String label;
        final int livre;
        final int enCours;
        final int nonLivre;

        CompactStatRow(String label, int livre, int enCours, int nonLivre) {
            this.label = label;
            this.livre = livre;
            this.enCours = enCours;
            this.nonLivre = nonLivre;
        }
    }

    private String normalizeEtat(String etat) {
        if (etat == null) {
            return "";
        }
        String cleaned = etat.trim().toLowerCase().replace("ã©", "e");
        return Normalizer.normalize(cleaned, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private String canonicalDashboardEtat(String etat) {
        String normalized = normalizeEtat(etat);
        switch (normalized) {
            case "livre":
            case "livree":
                return "Livré";
            case "non livre":
            case "non livré":
                return "Non livré";
            case "en cours":
                return "En cours";
            case "reporte":
            case "reporté":
                return "Reporté";
            case "error":
            case "erreur":
                return "Erreur";
            case "en_attente_retour":
            case "en attente retour":
            case "retour en attente depot":
            case "retour en attente dépôt":
            case "pending_return":
                return "EN_ATTENTE_RETOUR";
            case "retour_confirme":
            case "retour confirme":
            case "retourne depot":
            case "retourné dépôt":
            case "returned":
                return "RETOUR_CONFIRME";
            default:
                return etat != null ? etat : "En cours";
        }
    }

    private CardView creerCarteStats(String nom, int livres, int nonLivres, int enCours, int total, int couleurTitre) {
        CardView card = new CardView(requireContext());
        card.setRadius(dp(16));
        card.setCardElevation(dp(4));
        card.setUseCompatPadding(true);
        card.setCardBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.setMargins(0, 0, 0, dp(16));
        card.setLayoutParams(cardLp);

        // Header with avatar and name
        LinearLayout headerRow = new LinearLayout(getContext());
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        headerLp.setMargins(0, 0, 0, dp(12));
        headerRow.setLayoutParams(headerLp);

        // Left side: Avatar + Name
        LinearLayout leftHeaderSection = new LinearLayout(getContext());
        leftHeaderSection.setOrientation(LinearLayout.HORIZONTAL);
        leftHeaderSection.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        leftHeaderSection.setLayoutParams(leftLp);

        // Circular Avatar with Driver Initials
        TextView avatarView = new TextView(getContext());
        String initials = getInitials(nom);
        avatarView.setText(initials);
        avatarView.setGravity(Gravity.CENTER);
        avatarView.setTextColor(Color.WHITE);
        avatarView.setTextSize(12f);
        avatarView.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        avatarLp.setMargins(0, 0, dp(12), 0);
        avatarView.setLayoutParams(avatarLp);
        avatarView.setBackground(creerAvatarCircle(couleurTitre));

        // Driver Name (bold, prominent)
        TextView tvNom = new TextView(getContext());
        tvNom.setText(nom);
        tvNom.setTextSize(16f);
        tvNom.setTextColor(colorTextPrimary);
        tvNom.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams nomLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        tvNom.setLayoutParams(nomLp);

        leftHeaderSection.addView(avatarView);
        leftHeaderSection.addView(tvNom);

        // Right side: Total badge
        LinearLayout totalBadge = new LinearLayout(getContext());
        totalBadge.setOrientation(LinearLayout.HORIZONTAL);
        totalBadge.setGravity(Gravity.CENTER);
        totalBadge.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable badgeShape = new GradientDrawable();
        badgeShape.setShape(GradientDrawable.RECTANGLE);
        badgeShape.setCornerRadius(dp(99));
        badgeShape.setColor(Color.parseColor("#F5F5F5"));
        totalBadge.setBackground(badgeShape);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        totalBadge.setLayoutParams(badgeLp);

        TextView tvTotal = new TextView(getContext());
        tvTotal.setText(String.valueOf(total));
        tvTotal.setTextSize(14f);
        tvTotal.setTextColor(colorTextPrimary);
        tvTotal.setTypeface(null, Typeface.BOLD);
        totalBadge.addView(tvTotal);

        headerRow.addView(leftHeaderSection);
        headerRow.addView(totalBadge);
        content.addView(headerRow);

        if (total > 0) {
            LinearLayout barreRow = new LinearLayout(getContext());
            barreRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams barreLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(10)
            );
            barreLp.setMargins(0, dp(16), 0, dp(16));
            barreRow.setLayoutParams(barreLp);
            barreRow.setClipToOutline(true);

            GradientDrawable barreBackground = new GradientDrawable();
            barreBackground.setShape(GradientDrawable.RECTANGLE);
            barreBackground.setCornerRadius(dp(99));
            barreBackground.setColor(color(R.color.border_soft));
            barreRow.setBackground(barreBackground);

            if (livres > 0) {
                barreRow.addView(creerBarreSegment(colorGreen, livres, total));
            }
            if (enCours > 0) {
                barreRow.addView(creerBarreSegment(colorOrange, enCours, total));
            }
            if (nonLivres > 0) {
                barreRow.addView(creerBarreSegment(colorRed, nonLivres, total));
            }

            content.addView(barreRow);
        }

        LinearLayout chiffresRow = new LinearLayout(getContext());
        chiffresRow.setOrientation(LinearLayout.HORIZONTAL);
        chiffresRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams chiffresLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        chiffresRow.setLayoutParams(chiffresLp);
        chiffresRow.addView(creerChiffre("Livré", livres, colorGreen));
        chiffresRow.addView(creerChiffre("En cours", enCours, colorOrange));
        chiffresRow.addView(creerChiffre("Non livré", nonLivres, colorRed));
        content.addView(chiffresRow);

        card.addView(content);
        return card;
    }

    private View creerBarreSegment(int couleur, int valeur, int total) {
        View barre = new View(getContext());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT
        );
        p.weight = (float) valeur / total;
        barre.setLayoutParams(p);
        barre.setBackgroundColor(couleur);
        return barre;
    }

    private String getInitials(String name) {
        if (name == null || name.isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 0) return "?";
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(1, parts[0].length())).toUpperCase();
        }
        String first = parts[0].substring(0, Math.min(1, parts[0].length())).toUpperCase();
        String second = parts[1].substring(0, Math.min(1, parts[1].length())).toUpperCase();
        return (first + second).toUpperCase();
    }

    private GradientDrawable creerAvatarCircle(int color) {
        GradientDrawable avatarShape = new GradientDrawable();
        avatarShape.setShape(GradientDrawable.OVAL);
        avatarShape.setColor(color);
        return avatarShape;
    }

    private LinearLayout creerChiffre(String label, int valeur, int couleur) {
        LinearLayout col = new LinearLayout(getContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        col.setLayoutParams(p);

        // Large, bold number with semantic color
        TextView tvVal = new TextView(getContext());
        tvVal.setText(String.valueOf(valeur));
        tvVal.setTextSize(24f);
        tvVal.setTextColor(couleur);
        tvVal.setTypeface(null, Typeface.BOLD);
        tvVal.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        valLp.setMargins(0, 0, 0, dp(4));
        tvVal.setLayoutParams(valLp);

        // Muted label below the number
        TextView tvLabel = new TextView(getContext());
        tvLabel.setText(label);
        tvLabel.setTextSize(12f);
        tvLabel.setTextColor(colorTextLight);
        tvLabel.setGravity(Gravity.CENTER);

        col.addView(tvVal);
        col.addView(tvLabel);

        return col;
    }

    private GradientDrawable creerDotOnline() {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(colorGreen);
        dot.setStroke(dp(2), Color.WHITE);
        return dot;
    }

    private GradientDrawable creerFondBarre() {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(dp(999));
        shape.setColor(color(R.color.border_soft));
        return shape;
    }

    private int color(@ColorRes int colorRes) {
        return ContextCompat.getColor(requireContext(), colorRes);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
