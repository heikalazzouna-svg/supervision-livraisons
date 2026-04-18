package com.example.supervisionlivraisons.controleur;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.RetourRequest;
import com.example.supervisionlivraisons.models.LivraisonDetailResponse;

import org.json.JSONObject;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ScannerFragment extends Fragment {

    private PreviewView previewView;
    private TextView    tvResultat;
    private TextView    tvClient;
    private TextView    tvAdresse;
    private TextView    tvMontant;
    private TextView    tvEtat;
    private View        cardResultat;
    private View        btnConfirmerRetour;

    private int currentNocde = -1;
    private boolean currentIsPendingReturn = false;

    private ExecutorService cameraExecutor;
    private ApiService      api;
    private boolean         scanned = false;

    // Demander permission caméra
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) startCamera();
                        else Toast.makeText(getContext(),
                                "Permission caméra refusée",
                                Toast.LENGTH_SHORT).show();
                    }
            );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_scanner,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        previewView  = view.findViewById(R.id.previewView);
        tvResultat   = view.findViewById(R.id.tvResultat);
        tvClient     = view.findViewById(R.id.tvClient);
        tvAdresse    = view.findViewById(R.id.tvAdresse);
        tvMontant    = view.findViewById(R.id.tvMontant);
        tvEtat       = view.findViewById(R.id.tvEtat);
        cardResultat = view.findViewById(R.id.cardResultat);
        btnConfirmerRetour = view.findViewById(R.id.btnConfirmerRetour);

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Vérifier permission caméra
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }

        // Bouton scanner à nouveau
        view.findViewById(R.id.btnScannerANouv).setOnClickListener(v -> {
            scanned = false;
            currentNocde = -1;
            currentIsPendingReturn = false;
            cardResultat.setVisibility(View.GONE);
            btnConfirmerRetour.setVisibility(View.GONE);
            tvResultat.setText("Pointez vers un QR Code...");
        });

        btnConfirmerRetour.setOnClickListener(v -> ouvrirConfirmationRetour());
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(requireContext());

        future.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = future.get();

                // Preview
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // Analyse QR Code
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                                ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
                    if (scanned) {
                        imageProxy.close();
                        return;
                    }

                    // Configurer ML Kit
                    BarcodeScannerOptions options =
                            new BarcodeScannerOptions.Builder()
                                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                    .build();

                    BarcodeScanner scanner =
                            BarcodeScanning.getClient(options);

                    @SuppressWarnings("UnsafeOptInUsageError")
                    InputImage image = InputImage.fromMediaImage(
                            imageProxy.getImage(),
                            imageProxy.getImageInfo().getRotationDegrees()
                    );

                    scanner.process(image)
                            .addOnSuccessListener(barcodes -> {
                                for (Barcode barcode : barcodes) {
                                    String value = barcode.getRawValue();
                                    if (value != null && !scanned) {
                                        scanned = true;
                                        traiterQRCode(value);
                                    }
                                }
                            })
                            .addOnCompleteListener(task ->
                                    imageProxy.close());
                });

                // Sélectionner caméra arrière
                CameraSelector cameraSelector =
                        CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        getViewLifecycleOwner(),
                        cameraSelector,
                        preview,
                        imageAnalysis
                );

            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void traiterQRCode(String value) {
        requireActivity().runOnUiThread(() -> {
            try {
                // Parser le JSON du QR Code
                JSONObject json = new JSONObject(value);
                int    nocde   = json.getInt("nocde");
                String client  = json.getString("client");
                String tel     = json.getString("tel");
                String adresse = json.getString("adresse");
                double montant = json.getDouble("montant");
                String etat    = json.getString("etat");

                // Afficher les infos
                tvResultat.setText("✅ QR Code scanné — Cde #" + nocde);
                tvClient.setText("Client : " + client + " | " + tel);
                tvAdresse.setText("Adresse : " + adresse);
                tvMontant.setText(String.format(
                        "Montant : %.2f DT | Paiement : %s", montant, etat));
                tvEtat.setText("État : " + etat);
                cardResultat.setVisibility(View.VISIBLE);
                currentNocde = nocde;
                currentIsPendingReturn = isPendingReturn(etat);
                btnConfirmerRetour.setVisibility(currentIsPendingReturn
                    ? View.VISIBLE : View.GONE);

                if (!currentIsPendingReturn) {
                    Toast.makeText(getContext(),
                        "Ce colis n'est pas en attente de retour",
                        Toast.LENGTH_SHORT).show();
                }

            } catch (Exception e) {
                // Si QR Code non reconnu → chercher par nocde
                try {
                    int nocde = Integer.parseInt(value.trim());
                    chargerDepuisAPI(nocde);
                } catch (NumberFormatException ex) {
                    tvResultat.setText(
                            "❌ QR Code non reconnu : " + value);
                }
            }
        });
    }

    private void chargerDepuisAPI(int nocde) {
        tvResultat.setText("Chargement commande #" + nocde + "...");

        api.getDetail(nocde).enqueue(
                new Callback<LivraisonDetailResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<LivraisonDetailResponse> call,
                            @NonNull Response<LivraisonDetailResponse> r) {
                        if (r.isSuccessful() && r.body() != null) {
                            var lv = r.body().getLivraison();
                            tvResultat.setText(
                                    "✅ Commande #" + lv.getNocde() + " trouvée");
                            tvClient.setText(
                                    "Client : " + lv.getNomclt()
                                            + " | " + lv.getTelclt());
                            tvAdresse.setText("Adresse : " + lv.getAdrclt()
                                    + ", " + lv.getVilleclt());
                            tvEtat.setText("État : " + lv.getEtatliv());
                            cardResultat.setVisibility(View.VISIBLE);
                                currentNocde = lv.getNocde();
                                currentIsPendingReturn = isPendingReturn(lv.getEtatliv());
                                btnConfirmerRetour.setVisibility(currentIsPendingReturn
                                    ? View.VISIBLE : View.GONE);

                                if (!currentIsPendingReturn) {
                                Toast.makeText(getContext(),
                                    "Ce colis n'est pas en attente de retour",
                                    Toast.LENGTH_SHORT).show();
                                }
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<LivraisonDetailResponse> call,
                            @NonNull Throwable t) {
                        tvResultat.setText("❌ Erreur : " + t.getMessage());
                    }
                });
    }

    private void ouvrirConfirmationRetour() {
        if (!isAdded() || getContext() == null || currentNocde <= 0 || !currentIsPendingReturn) {
            return;
        }

        EditText input = new EditText(requireContext());
        input.setHint("Commentaire dépôt (optionnel)");
        input.setPadding(40, 24, 40, 12);

        new AlertDialog.Builder(requireContext())
                .setTitle("Confirmer le retour")
                .setMessage("Commande #" + currentNocde + " reçue au dépôt ?")
                .setView(input)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Confirmer", (dialog, which) -> {
                    String commentaire = input.getText().toString().trim();
                    api.validerRetourDepot(currentNocde, new RetourRequest("Depot", commentaire))
                            .enqueue(new Callback<Void>() {
                                @Override
                                public void onResponse(@NonNull Call<Void> call,
                                                       @NonNull Response<Void> response) {
                                    if (!isAdded() || getContext() == null) return;
                                    if (response.isSuccessful()) {
                                        Toast.makeText(getContext(),
                                                "Retour confirmé au dépôt",
                                                Toast.LENGTH_SHORT).show();
                                        btnConfirmerRetour.setVisibility(View.GONE);
                                        tvResultat.setText("Retour confirmé au dépôt");
                                    } else {
                                        Toast.makeText(getContext(),
                                                "Validation impossible",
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
                })
                .show();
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cameraExecutor.shutdown();
    }
}