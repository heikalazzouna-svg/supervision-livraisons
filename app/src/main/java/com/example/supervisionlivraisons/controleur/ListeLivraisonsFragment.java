package com.example.supervisionlivraisons.controleur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.adapter.LivraisonAdapter;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.Livraison;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListeLivraisonsFragment extends Fragment {

    // ✅ Plus de Binding — juste RecyclerView directement
    private RecyclerView recyclerView;
    private LivraisonAdapter adapter;
    private ApiService api;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // ✅ inflate direct sans Binding
        return inflater.inflate(R.layout.fragment_liste_livraisons,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ✅ findViewById sur le view
        recyclerView = view.findViewById(R.id.recyclerView);

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        adapter = new LivraisonAdapter(new ArrayList<>(), lv -> {});

        // ✅ Afficher le nom du livreur côté contrôleur
        adapter.setAfficherLivreur(true);

        recyclerView.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        loadLivraisons();
    }

    private void loadLivraisons() {
        api.getAllLivraisons(null, null)
                .enqueue(new Callback<List<Livraison>>() {

                    @Override
                    public void onResponse(@NonNull Call<List<Livraison>> call,
                                           @NonNull Response<List<Livraison>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            adapter.updateData(response.body());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Livraison>> call,
                                          @NonNull Throwable t) {
                        Toast.makeText(getContext(),
                                "Erreur : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}