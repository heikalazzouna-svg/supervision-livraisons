package com.example.supervisionlivraisons.livreur;

import android.os.Bundle;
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
import com.example.supervisionlivraisons.models.Livraison;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MesRetoursFragment extends Fragment {

    private RecyclerView recyclerView;
    private TextView tvNbRetours;
    private Button btnRetourAuxLivraisons;
    private ApiService api;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mes_retours, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerViewRetours);
        tvNbRetours = view.findViewById(R.id.tvNbRetours);
        btnRetourAuxLivraisons = view.findViewById(R.id.btnRetourAuxLivraisons);

        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);

        btnRetourAuxLivraisons.setOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        LivraisonAdapter adapter = new LivraisonAdapter(new ArrayList<>(), lv -> {});
        adapter.setAfficherEtat(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        api.getMesLivraisons().enqueue(new Callback<List<Livraison>>() {
            @Override
            public void onResponse(@NonNull Call<List<Livraison>> call,
                                   @NonNull Response<List<Livraison>> response) {
                if (!isAdded() || getContext() == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    List<Livraison> retours = new ArrayList<>();
                    for (Livraison livraison : response.body()) {
                        if (isPendingReturn(livraison.getEtatliv())) {
                            retours.add(livraison);
                        }
                    }
                    Collections.sort(retours, (a, b) -> Integer.compare(a.getNocde(), b.getNocde()));
                    adapter.updateData(retours);
                    tvNbRetours.setText(retours.size() + " retour(s) en véhicule");
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Livraison>> call,
                                  @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), "Erreur : " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean isPendingReturn(String etat) {
        if (etat == null) return false;
        String normalized = etat.trim().toLowerCase();
        return normalized.equals("en_attente_retour")
                || normalized.equals("en attente retour")
                || normalized.equals("retour en attente depot")
                || normalized.equals("retour en attente dépôt")
                || normalized.equals("pending_return");
    }
}