package com.example.supervisionlivraisons.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.adapter.DriverAdapter;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.Driver;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AssignDriverBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_NOCDE = "nocde";

    private RecyclerView recyclerViewDrivers;
    private DriverAdapter adapter;
    private ApiService api;
    private int nocde;
    private OnAssignmentComplete onAssignmentComplete;

    @FunctionalInterface
    public interface OnAssignmentComplete {
        void onComplete();
    }

    public static AssignDriverBottomSheet newInstance(int nocde) {
        AssignDriverBottomSheet fragment = new AssignDriverBottomSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_NOCDE, nocde);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnAssignmentComplete(OnAssignmentComplete callback) {
        this.onAssignmentComplete = callback;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_assign_driver, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerViewDrivers = view.findViewById(R.id.recyclerViewDrivers);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        if (getArguments() != null) {
            nocde = getArguments().getInt(ARG_NOCDE);
        }

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        adapter = new DriverAdapter(new ArrayList<>(), driver -> onDriverSelected(driver));

        recyclerViewDrivers.setLayoutManager(
                new LinearLayoutManager(requireContext()));
        recyclerViewDrivers.setAdapter(adapter);

        btnCancel.setOnClickListener(v -> dismiss());

        chargerLivreurs();
    }

    private void chargerLivreurs() {
        api.getListDrivers().enqueue(new Callback<List<Driver>>() {
            @Override
            public void onResponse(@NonNull Call<List<Driver>> call,
                                   @NonNull Response<List<Driver>> response) {
                if (!isAdded()) return;

                if (response.isSuccessful() && response.body() != null) {
                    adapter.updateData(response.body());
                } else {
                    Toast.makeText(getContext(),
                            "Erreur lors du chargement des livreurs",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Driver>> call,
                                  @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(getContext(),
                        "Erreur réseau : " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void onDriverSelected(Driver driver) {
        assignerLivraison(driver.getIdpers());
    }

    private void assignerLivraison(int idLivreur) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("livreur", idLivreur);

        api.assignDriverToOrder(nocde, body).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call,
                                   @NonNull Response<Void> response) {
                if (!isAdded()) return;

                if (response.isSuccessful()) {
                    Toast.makeText(getContext(),
                            "Commande assignée avec succès",
                            Toast.LENGTH_SHORT).show();

                    if (onAssignmentComplete != null) {
                        onAssignmentComplete.onComplete();
                    }

                    dismiss();
                } else {
                    Toast.makeText(getContext(),
                            "Erreur lors de l'assignation",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call,
                                  @NonNull Throwable t) {
                if (!isAdded()) return;
                Toast.makeText(getContext(),
                        "Erreur : " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
