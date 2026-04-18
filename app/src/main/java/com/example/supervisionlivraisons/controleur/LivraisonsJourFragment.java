package com.example.supervisionlivraisons.controleur;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.adapter.LivraisonAdapter;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.Livraison;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LivraisonsJourFragment extends Fragment {

    private RecyclerView     recyclerView;
    private LivraisonAdapter adapter;
    private ApiService       api;
    private EditText         etRecherche;
    private TextView         tvNbResultats;
    private TextView         tabTous;
    private TextView         tabDuJour;
    private TextView         tabNonAssignees;

    // Chips
    private TextView chipTout;
    private TextView chipEnAttente;
    private TextView chipEnCours;
    private TextView chipLivrees;
    private TextView chipProblemes;

    // Données complètes pour filtrage local
    private List<Livraison> toutesLivraisons = new ArrayList<>();
    private String          filtreActuel     = null;
    private int             modeActuel       = 0; // 0=Tous, 1=Du jour, 2=Non assignées

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_livraisons_jour,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView    = view.findViewById(R.id.recyclerView);
        etRecherche     = view.findViewById(R.id.etRecherche);
        tvNbResultats   = view.findViewById(R.id.tvNbResultats);
        tabTous         = view.findViewById(R.id.tabTous);
        tabDuJour       = view.findViewById(R.id.tabDuJour);
        tabNonAssignees = view.findViewById(R.id.tabNonAssignees);
        chipTout        = view.findViewById(R.id.chipTout);
        chipEnAttente   = view.findViewById(R.id.chipEnAttente);
        chipEnCours     = view.findViewById(R.id.chipEnCours);
        chipLivrees     = view.findViewById(R.id.chipLivrees);
        chipProblemes   = view.findViewById(R.id.chipProblemes);

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        adapter = new LivraisonAdapter(new ArrayList<>(), lv -> {});

        // ✅ Afficher le nom du livreur côté contrôleur
        adapter.setAfficherLivreur(true);
        adapter.setAfficherActions(false);
        adapter.setOnRejectClick(this::onRejectLivraisonClicked);
        adapter.setOnRemoveRejectedClick(this::onRemoveRejectedClicked);

        // ✅ Wire assignment button callback (Step 3)
        adapter.setOnAssignClick(nocde -> {
            com.example.supervisionlivraisons.ui.AssignDriverBottomSheet bottomSheet 
                = com.example.supervisionlivraisons.ui.AssignDriverBottomSheet.newInstance(nocde);
            bottomSheet.setOnAssignmentComplete(() -> {
                // Reload the current list after assignment
                if (modeActuel == 2) {
                    chargerLivraisonsNonAssignees();
                } else if (modeActuel == 1) {
                    chargerLivraisonsDuJour();
                } else {
                    chargerToutesLivraisons();
                }
            });
            bottomSheet.show(getChildFragmentManager(), "AssignDriver");
        });

        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        // ✅ Bascule principale : Tous / Du jour / Non assignées
        if (tabTous != null) {
            tabTous.setOnClickListener(v -> {
                modeActuel = 0;
                selectionnerOnglet();
                chargerToutesLivraisons();
            });
        }

        if (tabDuJour != null) {
            tabDuJour.setOnClickListener(v -> {
                modeActuel = 1;
                selectionnerOnglet();
                chargerLivraisonsDuJour();
            });
        }

        if (tabNonAssignees != null) {
            tabNonAssignees.setOnClickListener(v -> {
                modeActuel = 2;
                selectionnerOnglet();
                chargerLivraisonsNonAssignees();
            });
        }

        selectionnerOnglet();
        // ✅ Charger par défaut : Tous les livraisons (toutes les dates)
        chargerToutesLivraisons();

        // ✅ Chips filtres
        chipTout.setOnClickListener(v -> {
            filtreActuel = null;
            selectionnerChip(chipTout);
            appliquerFiltres();
        });

        chipEnAttente.setOnClickListener(v -> {
            filtreActuel = "En attente";
            selectionnerChip(chipEnAttente);
            appliquerFiltres();
        });

        chipEnCours.setOnClickListener(v -> {
            filtreActuel = "En cours";
            selectionnerChip(chipEnCours);
            appliquerFiltres();
        });

        chipLivrees.setOnClickListener(v -> {
            filtreActuel = "LIVREES";
            selectionnerChip(chipLivrees);
            appliquerFiltres();
        });

        chipProblemes.setOnClickListener(v -> {
                        filtreActuel = "PROBLEMES";
            selectionnerChip(chipProblemes);
            appliquerFiltres();
        });

        // ✅ Recherche texte en temps réel
        etRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                                          int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s,
                                      int start, int before, int count) {
                appliquerFiltres();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void chargerToutesLivraisons() {
        adapter.setAfficherActions(false);
        api.getAllLivraisons(null, null)
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Response<List<Livraison>> r) {

                        if (!isAdded() || getContext() == null) return;

                        if (r.isSuccessful() && r.body() != null) {
                            toutesLivraisons = r.body();
                            appliquerFiltres();
                        } else {
                            Toast.makeText(getContext(),
                                    "Erreur : " + r.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(),
                                "Erreur réseau : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void chargerLivraisonsDuJour() {
        adapter.setAfficherActions(false);
        api.getLivraisonsJour(null, null, null, null)
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Response<List<Livraison>> r) {

                        if (!isAdded() || getContext() == null) return;

                        if (r.isSuccessful() && r.body() != null) {
                            toutesLivraisons = r.body();
                            appliquerFiltres();
                        } else {
                            Toast.makeText(getContext(),
                                    "Erreur : " + r.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(),
                                "Erreur réseau : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void chargerLivraisonsNonAssignees() {
        adapter.setAfficherActions(true);
        api.getLivraisonsNonAssignees(null, null, null, null, null)
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Response<List<Livraison>> r) {

                        if (!isAdded() || getContext() == null) return;

                        if (r.isSuccessful() && r.body() != null) {
                            toutesLivraisons = r.body();
                            appliquerFiltres();
                        } else {
                            Toast.makeText(getContext(),
                                    "Erreur : " + r.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<List<Livraison>> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(),
                                "Erreur réseau : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ✅ Appliquer filtres chips + recherche texte
    private void appliquerFiltres() {
        if (!isAdded() || getContext() == null) return;

        String recherche = etRecherche.getText()
                .toString().trim().toLowerCase();

        List<Livraison> resultats = new ArrayList<>();

        for (Livraison lv : toutesLivraisons) {

            boolean isUnassigned = isUnassigned(lv);

            // Filtrage par mode
            if (modeActuel == 0) {
                // Mode Tous : afficher todos les livrasons ASSIGNEES (not unassigned)
                if (isUnassigned) continue;
            } else if (modeActuel == 1) {
                // Mode Du jour : afficher todos les livrasons ASSIGNEES (not unassigned)
                if (isUnassigned) continue;
            } else if (modeActuel == 2) {
                // Mode Non assignées : afficher solo els livrasons UNASSIGNED
                if (!isUnassigned) continue;
            }

            // Filtre par état (chip)
            if (filtreActuel != null) {
                String etat = lv.getEtatliv() != null
                        ? lv.getEtatliv() : "";
                String normalized = normalizeEtat(etat);
                if ("PROBLEMES".equals(filtreActuel)) {
                    boolean isProblem = normalized.equals("non livré")
                            || normalized.equals("non livre")
                            || normalized.equals("reporté")
                            || normalized.equals("reporte")
                            || normalized.equals("erreur")
                            || normalized.equals("error")
                            || normalized.equals("en_attente_retour")
                            || normalized.equals("en attente retour")
                            || normalized.equals("retour en attente depot")
                            || normalized.equals("retour en attente dépôt")
                            || normalized.equals("retour_confirme")
                            || normalized.equals("retour confirme")
                            || normalized.equals("returned")
                            || normalized.equals("retourne depot")
                            || normalized.equals("retourné dépôt");
                    if (!isProblem) continue;
                } else if ("LIVREES".equals(filtreActuel)) {
                    boolean isDelivered = normalized.equals("livre")
                            || normalized.equals("livré")
                            || normalized.equals("livree")
                            || normalized.equals("livrã©");
                    if (!isDelivered) continue;
                } else if (!normalized.equals(normalizeEtat(filtreActuel))) {
                    continue;
                }
            }

            // Filtre par texte recherche
            if (!recherche.isEmpty()) {
                String nomClient = lv.getNomclt() != null
                        ? lv.getNomclt().toLowerCase() : "";
                String nomLivreur = lv.getNompers() != null
                        ? lv.getNompers().toLowerCase() : "";
                String nocde = String.valueOf(lv.getNocde());

                boolean match = nomClient.contains(recherche)
                        || nomLivreur.contains(recherche)
                        || nocde.contains(recherche);

                if (!match) continue;
            }

            resultats.add(lv);
        }

        // Mettre à jour la liste
        Collections.sort(resultats, new Comparator<Livraison>() {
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
        adapter.updateData(resultats);

        // Afficher nombre de résultats
        tvNbResultats.setText(
                resultats.size() + " livraison(s) trouvée(s)");

        if (tabTous != null && tabDuJour != null && tabNonAssignees != null) {
            if (modeActuel == 0) {
                // Mode Tous
                tabTous.setText("Tous (" + resultats.size() + ")");
                tabDuJour.setText("Du jour");
                tabNonAssignees.setText("Non assignées");
            } else if (modeActuel == 1) {
                // Mode Du jour
                tabTous.setText("Tous");
                tabDuJour.setText("Du jour (" + resultats.size() + ")");
                tabNonAssignees.setText("Non assignées");
            } else if (modeActuel == 2) {
                // Mode Non assignées
                tabTous.setText("Tous");
                tabDuJour.setText("Du jour");
                tabNonAssignees.setText("Non assignées (" + resultats.size() + ")");
            }
        }
    }

    // ✅ Changer le style du chip sélectionné
    private void selectionnerChip(TextView chipSelectionne) {
        if (!isAdded() || getContext() == null) return;

        // Remettre tous à normal
        TextView[] tousChips = {
                chipTout, chipEnAttente, chipEnCours,
                chipLivrees, chipProblemes
        };

        for (TextView chip : tousChips) {
            chip.setBackground(
                    androidx.core.content.ContextCompat
                            .getDrawable(requireContext(),
                                    R.drawable.chip_normal));
            chip.setTextColor(
                    android.graphics.Color.parseColor("#64748B"));
            chip.setTypeface(null,
                    android.graphics.Typeface.NORMAL);
        }

        // Sélectionner le chip cliqué
        chipSelectionne.setBackground(
                androidx.core.content.ContextCompat
                        .getDrawable(requireContext(),
                                R.drawable.chip_selected));
        chipSelectionne.setTextColor(
                android.graphics.Color.parseColor("#2563EB"));
        chipSelectionne.setTypeface(null,
                android.graphics.Typeface.BOLD);
    }

    private String normalizeEtat(String etat) {
        if (etat == null) {
            return "";
        }
        String cleaned = etat.trim().toLowerCase().replace("ã©", "e");
        return Normalizer.normalize(cleaned, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    private boolean isUnassigned(Livraison lv) {
        String nomLivreur = lv.getNompers().trim();
        String prenomLivreur = lv.getPrenompers().trim();
        return nomLivreur.isEmpty() && prenomLivreur.isEmpty();
    }

    private void selectionnerOnglet() {
        if (!isAdded() || getContext() == null || tabTous == null || tabDuJour == null || tabNonAssignees == null) {
            return;
        }

        // Reset all tabs
        tabTous.setBackground(
                androidx.core.content.ContextCompat
                        .getDrawable(requireContext(), R.drawable.chip_normal));
        tabTous.setTextColor(android.graphics.Color.parseColor("#64748B"));
        tabTous.setTypeface(null, android.graphics.Typeface.NORMAL);

        tabDuJour.setBackground(
                androidx.core.content.ContextCompat
                        .getDrawable(requireContext(), R.drawable.chip_normal));
        tabDuJour.setTextColor(android.graphics.Color.parseColor("#64748B"));
        tabDuJour.setTypeface(null, android.graphics.Typeface.NORMAL);

        tabNonAssignees.setBackground(
                androidx.core.content.ContextCompat
                        .getDrawable(requireContext(), R.drawable.chip_normal));
        tabNonAssignees.setTextColor(android.graphics.Color.parseColor("#64748B"));
        tabNonAssignees.setTypeface(null, android.graphics.Typeface.NORMAL);

        // Highlight selected tab
        if (modeActuel == 0) {
            // Mode Tous
            adapter.setAfficherActions(false);
            tabTous.setBackground(
                    androidx.core.content.ContextCompat
                            .getDrawable(requireContext(), R.drawable.chip_selected));
            tabTous.setTextColor(android.graphics.Color.parseColor("#2563EB"));
            tabTous.setTypeface(null, android.graphics.Typeface.BOLD);
        } else if (modeActuel == 1) {
            // Mode Du jour
            adapter.setAfficherActions(false);
            tabDuJour.setBackground(
                    androidx.core.content.ContextCompat
                            .getDrawable(requireContext(), R.drawable.chip_selected));
            tabDuJour.setTextColor(android.graphics.Color.parseColor("#2563EB"));
            tabDuJour.setTypeface(null, android.graphics.Typeface.BOLD);
        } else if (modeActuel == 2) {
            // Mode Non assignées
            adapter.setAfficherActions(true);
            tabNonAssignees.setBackground(
                    androidx.core.content.ContextCompat
                            .getDrawable(requireContext(), R.drawable.chip_selected));
            tabNonAssignees.setTextColor(android.graphics.Color.parseColor("#2563EB"));
            tabNonAssignees.setTypeface(null, android.graphics.Typeface.BOLD);
        }
    }

    private void onRejectLivraisonClicked(int nocde) {
        if (modeActuel != 2) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Rejeter cette livraison ?")
                .setMessage("Cette commande sera marquee comme rejetee (cliente a annule).")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Rejeter", (dialog, which) -> rejectLivraison(nocde))
                .show();
    }

    private void rejectLivraison(int nocde) {
        Map<String, Object> body = new HashMap<>();
        body.put("remarques", "Annulee par le client");

        api.rejectLivraison(nocde, body)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (!isAdded() || getContext() == null) return;

                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(), "Livraison marquee comme rejetee", Toast.LENGTH_SHORT).show();
                            chargerLivraisonsNonAssignees();
                        } else {
                            Toast.makeText(getContext(), "Impossible de rejeter (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(), "Erreur reseau : " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void onRemoveRejectedClicked(int nocde) {
        if (modeActuel != 2) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Supprimer cette livraison ?")
                .setMessage("Cette commande rejetee sera archivee et retiree de la liste active.")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (dialog, which) -> archiveRejectedLivraison(nocde))
                .show();
    }

    private void archiveRejectedLivraison(int nocde) {
        api.archiveRejectedLivraison(nocde)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (!isAdded() || getContext() == null) return;

                        if (response.isSuccessful()) {
                            for (int i = toutesLivraisons.size() - 1; i >= 0; i--) {
                                if (toutesLivraisons.get(i).getNocde() == nocde) {
                                    toutesLivraisons.remove(i);
                                }
                            }
                            appliquerFiltres();
                            Toast.makeText(getContext(), "Livraison retiree de la liste", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "Impossible de supprimer (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        Toast.makeText(getContext(), "Erreur reseau : " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean isRejectedStatus(String etat) {
        String normalized = normalizeEtat(etat);
        return normalized.equals("rejete") || normalized.equals("rejetee") || normalized.equals("rejeté");
    }
}