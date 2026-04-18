package com.example.supervisionlivraisons.livreur;

import android.content.Intent;
import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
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

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.ArticleLigne;
import com.example.supervisionlivraisons.models.LivraisonDetail;
import com.example.supervisionlivraisons.models.LivraisonDetailResponse;
import com.example.supervisionlivraisons.models.RetourRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetailLivraisonFragment extends Fragment {

    // ✅ findViewById — plus de Binding
    private TextView tvTitre, tvClient, tvAdresse;
    private TextView tvModepay, tvArticles, tvTotal;
    private Button btnAppeler, btnMaps, btnModifier, btnRetour, btnUrgence;

    private ApiService api;
    private String telClient = "";
    private int nocde;

        private static final String[] RETURN_REASONS = {
            "Sélectionner un motif...",
            "Client Absent",
            "Refusé",
            "Adresse Fausse",
            "Injoignable"
        };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_detail_livraison,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ✅ Initialiser tous les éléments avec findViewById
        tvTitre    = view.findViewById(R.id.tvTitre);
        tvClient   = view.findViewById(R.id.tvClient);
        tvAdresse  = view.findViewById(R.id.tvAdresse);
        tvModepay  = view.findViewById(R.id.tvModepay);
        tvArticles = view.findViewById(R.id.tvArticles);
        tvTotal    = view.findViewById(R.id.tvTotal);
        btnAppeler = view.findViewById(R.id.btnAppeler);
        btnMaps    = view.findViewById(R.id.btnMaps);
        btnModifier = view.findViewById(R.id.btnModifier);
        btnRetour  = view.findViewById(R.id.btnRetour);
        btnUrgence  = view.findViewById(R.id.btnUrgence);

        // Les livreurs ne peuvent ni voir ni modifier l'etat de livraison.
        View tvEtat = view.findViewById(R.id.tvEtat);
        if (tvEtat != null) tvEtat.setVisibility(View.GONE);
        btnModifier.setVisibility(View.GONE);

        nocde = getArguments() != null ? getArguments().getInt("nocde") : 0;
        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        // Charger le détail depuis l'API
        api.getDetail(nocde).enqueue(new Callback<LivraisonDetailResponse>() {

            @Override
            public void onResponse(@NonNull Call<LivraisonDetailResponse> call,
                                   @NonNull Response<LivraisonDetailResponse> r) {
                if (!r.isSuccessful() || r.body() == null) return;

                LivraisonDetail lv = r.body().getLivraison();
                telClient = lv.getTelclt();

                tvTitre.setText("Commande #" + lv.getNocde());
                tvClient.setText(lv.getNomclt() + "  |  " + lv.getTelclt());
                tvAdresse.setText(lv.getAdrclt() + ", "
                        + lv.getVilleclt() + " " + lv.getCodePostal());
                tvModepay.setText("Paiement : " + lv.getModepay());

                double total = 0;
                StringBuilder sb = new StringBuilder();
                for (ArticleLigne a : r.body().getArticles()) {
                    total += a.getTotal();
                    sb.append(a.getDesignation())
                            .append(" x").append(a.getQtecde())
                            .append(" = ").append(a.getTotal())
                            .append(" DT\n");
                }
                tvArticles.setText(sb.toString());
                tvTotal.setText(String.format("Total : %.2f DT", total));
            }

            @Override
            public void onFailure(@NonNull Call<LivraisonDetailResponse> call,
                                  @NonNull Throwable t) {
                Toast.makeText(getContext(),
                        "Erreur : " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });

        // Bouton Appeler
        btnAppeler.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + telClient));
            startActivity(intent);
        });

        // Bouton Google Maps
        btnMaps.setOnClickListener(v -> {
            String adresse = tvAdresse.getText().toString();
            Uri uri = Uri.parse("geo:0,0?q=" + Uri.encode(adresse));
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        });

        btnRetour.setOnClickListener(v -> ouvrirDialogRetour());

        // Bouton Urgence
        btnUrgence.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putInt("nocde", nocde);
            args.putString("telclt", telClient);
            Navigation.findNavController(v)
                    .navigate(R.id.to_urgence, args);
        });
    }

    private void ouvrirDialogRetour() {
        if (!isAdded() || getContext() == null) return;

        View dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_retour_livraison, null, false);
        Spinner spinnerMotif = dialogView.findViewById(R.id.spinnerMotifRetour);
        EditText etCommentaire = dialogView.findViewById(R.id.etCommentaireRetour);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_spinner_item,
            RETURN_REASONS
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMotif.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
            .setTitle("Signaler un retour")
            .setView(dialogView)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Confirmer", null)
            .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                int selected = spinnerMotif.getSelectedItemPosition();
                if (selected <= 0) {
                Toast.makeText(requireContext(),
                    "Sélectionnez un motif de retour",
                    Toast.LENGTH_SHORT).show();
                return;
                }

                String motif = String.valueOf(spinnerMotif.getSelectedItem());
                String details = etCommentaire.getText().toString().trim();
                signalerRetour(motif, details);
                dialog.dismiss();
            }));

        dialog.show();
    }

    private void signalerRetour(String motif, String details) {
        api.signalerRetour(nocde, new RetourRequest(motif, details))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call,
                                           @NonNull Response<Void> response) {
                        if (!isAdded() || getContext() == null) return;

                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(),
                                    "Retour signale: remettre au depot",
                                    Toast.LENGTH_LONG).show();
                            Navigation.findNavController(requireView()).popBackStack();
                        } else {
                            Toast.makeText(getContext(),
                                    "Impossible de signaler le retour",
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
}