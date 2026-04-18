package com.example.supervisionlivraisons.controleur;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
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
import com.example.supervisionlivraisons.models.Statistiques;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.SimpleDateFormat;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StatistiquesFragment extends Fragment {

    private PieChart  pieChart;
    private BarChart  barChart;
    private LineChart lineChart;
    private TextView  tvTaux;
    private TextView  tvTotalMois;
    private TextView  tvTotalJour;
    private TextView  tvMontantJour;
    private TextView  tvDerniereMAJ;
    private LinearLayout layoutRetoursParMotif;
    private ApiService api;

    // Mise à jour automatique toutes les 30 secondes
    private final Handler handler  = new Handler();
    private final int     INTERVAL = 30000;

    private final Runnable autoRefresh = new Runnable() {
        @Override
        public void run() {
            loadStatistiques();
            handler.postDelayed(this, INTERVAL);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_statistiques,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        pieChart      = view.findViewById(R.id.pieChart);
        barChart      = view.findViewById(R.id.barChart);
        lineChart     = view.findViewById(R.id.lineChart);
        tvTaux        = view.findViewById(R.id.tvTaux);
        tvTotalMois   = view.findViewById(R.id.tvTotalMois);
        tvTotalJour   = view.findViewById(R.id.tvTotalJour);
        tvMontantJour = view.findViewById(R.id.tvMontantJour);
        tvDerniereMAJ = view.findViewById(R.id.tvDerniereMAJ);
        layoutRetoursParMotif = view.findViewById(R.id.layoutRetoursParMotif);

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        configurerPieChart();
        configurerBarChart();
        configurerLineChart();

        loadStatistiques();

        // Démarrer mise à jour automatique
        handler.postDelayed(autoRefresh, INTERVAL);
    }

    private void configurerPieChart() {
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setHoleRadius(40f);
        pieChart.setTransparentCircleRadius(45f);
        pieChart.setCenterText("États\ndu jour");
        pieChart.setCenterTextSize(13f);
        pieChart.setEntryLabelColor(Color.WHITE);
        pieChart.setEntryLabelTextSize(12f);
        pieChart.animateY(1000);
        pieChart.getLegend().setOrientation(Legend.LegendOrientation.VERTICAL);
        pieChart.getLegend().setHorizontalAlignment(
                Legend.LegendHorizontalAlignment.RIGHT);
    }

    private void configurerBarChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.animateY(1000);
        barChart.getXAxis().setDrawGridLines(false);
        barChart.getAxisRight().setEnabled(false);
        barChart.getXAxis().setGranularity(1f);
        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisLeft().setGranularity(1f);
        barChart.getAxisLeft().setGranularityEnabled(true);
        barChart.getAxisLeft().setLabelCount(7, true);
        barChart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, com.github.mikephil.charting.components.AxisBase axis) {
                return String.valueOf(Math.round(value));
            }
        });
    }

    private void configurerLineChart() {
        lineChart.getDescription().setEnabled(false);
        lineChart.setDrawGridBackground(false);
        lineChart.animateX(1000);
        lineChart.getXAxis().setDrawGridLines(false);
        lineChart.getAxisRight().setEnabled(false);
        lineChart.getXAxis().setGranularity(1f);
    }

    private void loadStatistiques() {
        api.getStatistiques().enqueue(new Callback<Statistiques>() {

            @Override
            public void onResponse(@NonNull Call<Statistiques> call,
                                   @NonNull Response<Statistiques> r) {
                if (!r.isSuccessful() || r.body() == null) return;
                Statistiques stats = r.body();

                mettreAJourPieChart(stats);
                mettreAJourBarChart(stats);
                mettreAJourLineChart(stats);
                afficherRetoursParMotif(stats);

                // ✅ Cartes résumé
                tvTotalJour.setText(
                        String.valueOf(stats.getTotalJour()));
                tvMontantJour.setText(
                        String.format("%.1f", stats.getMontantJour()));
                tvTaux.setText(stats.getTaux() + "%");
                tvTotalMois.setText(
                        "Total livraisons ce mois : " + stats.getTotalMois());

                // Heure dernière MAJ
                SimpleDateFormat sdf = new SimpleDateFormat(
                        "HH:mm:ss", Locale.getDefault());
                tvDerniereMAJ.setText(
                        "Dernière mise à jour : " + sdf.format(new Date()));
            }

            @Override
            public void onFailure(@NonNull Call<Statistiques> call,
                                  @NonNull Throwable t) {
                if (getContext() != null)
                    Toast.makeText(getContext(),
                            "Erreur : " + t.getMessage(),
                            Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mettreAJourPieChart(Statistiques stats) {
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        if (stats.getEtats() != null) {
            for (Statistiques.EtatStat e : stats.getEtats()) {
                entries.add(new PieEntry(e.getTotal(), e.getEtatliv()));
                colors.add(getEtatColor(e.getEtatliv()));
            }
        }
        if (entries.isEmpty()) {
            entries.add(new PieEntry(1, "Aucune livraison"));
            colors.add(Color.parseColor("#90A4AE"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        pieChart.setData(new PieData(dataSet));
        pieChart.invalidate();
    }

    private int getEtatColor(String etatliv) {
        String normalized = normalizeEtat(etatliv);

        if (normalized.contains("LIVREE") || normalized.contains("LIVRE")) {
            return Color.parseColor("#2E7D32");
        }
        if (normalized.contains("EN COURS") || normalized.contains("EN_COURS") || normalized.equals("ENCOURS")) {
            return Color.parseColor("#1E88E5");
        }
        if (normalized.contains("RETOUR_CONFIRME") || normalized.contains("RETOUR CONFIRME")) {
            return Color.parseColor("#8B1E3F");
        }
        if (normalized.contains("ATTENTE_RETOUR") || normalized.contains("ATTENTE RETOUR") || normalized.contains("EN_ATTENTE_RETOUR")) {
            return Color.parseColor("#F48FB1");
        }
        if (normalized.contains("EN ATTENTE") || normalized.contains("EN_ATTENTE")) {
            return Color.parseColor("#F9A825");
        }

        return Color.parseColor("#90A4AE");
    }

    private String normalizeEtat(String etat) {
        if (etat == null) {
            return "";
        }
        String sansAccent = Normalizer.normalize(etat, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sansAccent.trim().toUpperCase(Locale.ROOT);
    }

    private void mettreAJourBarChart(Statistiques stats) {
        List<BarEntry> entries = new ArrayList<>();
        List<String>   labels  = new ArrayList<>();
        float maxValue = 0f;

        if (stats.getParLivreur() != null) {
            int i = 0;
            for (Statistiques.LivreurStat ls : stats.getParLivreur()) {
                entries.add(new BarEntry(i, ls.getTotal()));
                if (ls.getTotal() > maxValue) {
                    maxValue = ls.getTotal();
                }
                labels.add(ls.getNompers());
                i++;
            }
        }

        BarDataSet dataSet = new BarDataSet(entries, "Livraisons");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(12f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getBarLabel(BarEntry barEntry) {
                return String.valueOf(Math.round(barEntry.getY()));
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);
        barChart.setData(barData);
        barChart.getAxisLeft().setAxisMaximum(Math.max(6f, (float) Math.ceil(maxValue)));
        barChart.getXAxis().setValueFormatter(
                new IndexAxisValueFormatter(labels));
        barChart.invalidate();
    }

    // ✅ NOUVEAU — Graphique historique 7 jours
    private void mettreAJourLineChart(Statistiques stats) {
        List<Entry>  entriesTotal  = new ArrayList<>();
        List<Entry>  entriesLivres = new ArrayList<>();
        List<String> labels        = new ArrayList<>();

        if (stats.getHistorique7j() != null) {
            int i = 0;
            for (Statistiques.HistoriqueJour h : stats.getHistorique7j()) {
                entriesTotal.add(new Entry(i, h.getTotal()));
                entriesLivres.add(new Entry(i, h.getLivres()));
                labels.add(h.getJour());
                i++;
            }
        }

        // Ligne total livraisons
        LineDataSet setTotal = new LineDataSet(entriesTotal, "Total");
        setTotal.setColor(Color.parseColor("#2E75B6"));
        setTotal.setCircleColor(Color.parseColor("#2E75B6"));
        setTotal.setLineWidth(2f);
        setTotal.setCircleRadius(4f);
        setTotal.setValueTextSize(10f);
        setTotal.setDrawFilled(true);
        setTotal.setFillColor(Color.parseColor("#AEC6E8"));
        setTotal.setFillAlpha(80);

        // Ligne livraisons réussies
        LineDataSet setLivres = new LineDataSet(entriesLivres, "Livrés");
        setLivres.setColor(Color.parseColor("#1F8A70"));
        setLivres.setCircleColor(Color.parseColor("#1F8A70"));
        setLivres.setLineWidth(2f);
        setLivres.setCircleRadius(4f);
        setLivres.setValueTextSize(10f);
        setLivres.setDrawFilled(true);
        setLivres.setFillColor(Color.parseColor("#9FE1CB"));
        setLivres.setFillAlpha(80);

        LineData lineData = new LineData(setTotal, setLivres);
        lineChart.setData(lineData);
        lineChart.getXAxis().setValueFormatter(
                new IndexAxisValueFormatter(labels));
        lineChart.invalidate();
    }

    private void afficherRetoursParMotif(Statistiques stats) {
        if (!isAdded() || getContext() == null || layoutRetoursParMotif == null) {
            return;
        }

        layoutRetoursParMotif.removeAllViews();

        if (stats.getRetoursParMotif() == null || stats.getRetoursParMotif().isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Aucun retour à analyser");
            empty.setTextSize(13f);
            empty.setTextColor(Color.parseColor("#64748B"));
            layoutRetoursParMotif.addView(empty);
            return;
        }

        for (Statistiques.RetourMotifStat motif : stats.getRetoursParMotif()) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(20, 16, 20, 16);
            card.setBackgroundColor(Color.WHITE);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, 12);
            card.setLayoutParams(params);

            TextView tvMotif = new TextView(requireContext());
            tvMotif.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvMotif.setText(motif.getMotif());
            tvMotif.setTextColor(Color.parseColor("#0F172A"));
            tvMotif.setTypeface(null, Typeface.BOLD);

            TextView tvTotal = new TextView(requireContext());
            tvTotal.setText(String.valueOf(motif.getTotal()));
            tvTotal.setTextColor(Color.parseColor("#C0392B"));
            tvTotal.setTypeface(null, Typeface.BOLD);

            card.addView(tvMotif);
            card.addView(tvTotal);
            layoutRetoursParMotif.addView(card);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(autoRefresh);
    }
}
