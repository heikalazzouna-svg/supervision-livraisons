package com.example.supervisionlivraisons.livreur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.UpdateRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ModifierLivraisonFragment extends Fragment {

    // ✅ findViewById — plus de Binding
    private TextView tvTitre;
    private RadioButton rbLivre, rbNonLivre, rbReporte, rbEnCours;
    private EditText etRemarques;
    private Button btnEnregistrer;

    private ApiService api;
    private int nocde;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_modifier_livraison,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ✅ Initialiser tous les éléments avec findViewById
        tvTitre       = view.findViewById(R.id.tvTitre);
        rbLivre       = view.findViewById(R.id.rbLivre);
        rbNonLivre    = view.findViewById(R.id.rbNonLivre);
        rbReporte     = view.findViewById(R.id.rbReporte);
        rbEnCours     = view.findViewById(R.id.rbEnCours);
        etRemarques   = view.findViewById(R.id.etRemarques);
        btnEnregistrer = view.findViewById(R.id.btnEnregistrer);

        nocde = getArguments() != null ? getArguments().getInt("nocde") : 0;
        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        tvTitre.setText("Modifier Commande #" + nocde);

        btnEnregistrer.setOnClickListener(v -> {

            // Déterminer l'état sélectionné
            String etat;
            if (rbLivre.isChecked())         etat = "Livré";
            else if (rbNonLivre.isChecked()) etat = "Non livré";
            else if (rbReporte.isChecked())  etat = "Reporté";
            else                             etat = "En cours";

            String remarques = etRemarques.getText().toString().trim();

            // Remarque obligatoire si Non livré ou Reporté
            if ((etat.equals("Non livré") || etat.equals("Reporté"))
                    && remarques.isEmpty()) {
                Toast.makeText(getContext(),
                        "Remarque obligatoire", Toast.LENGTH_SHORT).show();
                return;
            }

            api.updateLivraison(nocde, new UpdateRequest(etat, remarques))
                    .enqueue(new Callback<Void>() {

                        @Override
                        public void onResponse(@NonNull Call<Void> call,
                                               @NonNull Response<Void> r) {
                            Toast.makeText(getContext(),
                                    "Livraison mise à jour",
                                    Toast.LENGTH_SHORT).show();
                            requireActivity().onBackPressed();
                        }

                        @Override
                        public void onFailure(@NonNull Call<Void> call,
                                              @NonNull Throwable t) {
                            Toast.makeText(getContext(),
                                    "Erreur : " + t.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}