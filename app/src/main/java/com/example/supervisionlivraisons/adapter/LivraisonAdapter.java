package com.example.supervisionlivraisons.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.models.Livraison;

import java.text.Normalizer;
import java.util.List;

public class LivraisonAdapter
        extends RecyclerView.Adapter<LivraisonAdapter.ViewHolder> {

    public interface OnItemClick {
        void onClick(Livraison livraison);
    }

    public interface OnAssignClick {
        void onClick(int nocde);
    }

    public interface OnRejectClick {
        void onClick(int nocde);
    }

    public interface OnRemoveRejectedClick {
        void onClick(int nocde);
    }

    private List<Livraison> items;
    private final OnItemClick listener;
    private OnAssignClick onAssignClick;
    private OnRejectClick onRejectClick;
    private OnRemoveRejectedClick onRemoveRejectedClick;
    private boolean afficherLivreur = false;
    private boolean afficherEtat = true;
    private boolean afficherActions = false;

    private String normalizeEtat(String etat) {
        if (etat == null) return "";
        String cleaned = etat.trim().toLowerCase();
        cleaned = cleaned.replace("ã©", "e");
        cleaned = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return cleaned;
    }

    private String formatEtatLabel(String etat) {
        String normalized = normalizeEtat(etat);
        if (normalized.startsWith("livr")) {
            return "Livree";
        }
        if (normalized.equals("en_attente_retour")
                || normalized.equals("en attente retour")
                || normalized.equals("retour en attente depot")
                || normalized.equals("pending_return")) {
            return "En attente retour";
        }
        if (normalized.equals("retour_confirme")
                || normalized.equals("retour confirme")
                || normalized.equals("retourne depot")
                || normalized.equals("returned")) {
            return "Retour confirme";
        }
        return etat == null ? "En cours" : etat;
    }

    public LivraisonAdapter(List<Livraison> items,
                            OnItemClick listener) {
        this.items    = items;
        this.listener = listener;
        this.onAssignClick = null;
        this.onRejectClick = null;
        this.onRemoveRejectedClick = null;
    }

    public void setOnAssignClick(OnAssignClick callback) {
        this.onAssignClick = callback;
    }

    public void setOnRejectClick(OnRejectClick callback) {
        this.onRejectClick = callback;
    }

    public void setOnRemoveRejectedClick(OnRemoveRejectedClick callback) {
        this.onRemoveRejectedClick = callback;
    }

    public void setAfficherLivreur(boolean afficher) {
        this.afficherLivreur = afficher;
    }

    public void setAfficherEtat(boolean afficher) {
        this.afficherEtat = afficher;
    }

    public void setAfficherActions(boolean afficher) {
        this.afficherActions = afficher;
    }

    public static class ViewHolder
            extends RecyclerView.ViewHolder {
        TextView     tvCommande, tvEtat;
        TextView     tvAdresse, tvTelephone;
        TextView     tvDate, tvMontant;
        TextView     tvLivreur, tvModepay;
        TextView     tvRemarque;
        LinearLayout layoutLivreur, layoutButtonsActions;
        Button       btnAssignerLivreur, btnRejeterLivraison;
        ImageButton  btnRemoveRejected;

        public ViewHolder(View itemView) {
            super(itemView);
            tvCommande    = itemView.findViewById(R.id.tvCommande);
            tvEtat        = itemView.findViewById(R.id.tvEtat);
            tvAdresse     = itemView.findViewById(R.id.tvAdresse);
            tvTelephone   = itemView.findViewById(R.id.tvTelephone);
            tvDate        = itemView.findViewById(R.id.tvDate);
            tvMontant     = itemView.findViewById(R.id.tvMontant);
            tvLivreur     = itemView.findViewById(R.id.tvLivreur);
            tvModepay     = itemView.findViewById(R.id.tvModepay);
            tvRemarque    = itemView.findViewById(R.id.tvRemarque);
            layoutLivreur = itemView.findViewById(R.id.layoutLivreur);
            layoutButtonsActions = itemView.findViewById(R.id.layoutButtonsActions);
            btnAssignerLivreur = itemView.findViewById(R.id.btnAssignerLivreur);
            btnRejeterLivraison = itemView.findViewById(R.id.btnRejeterLivraison);
            btnRemoveRejected = itemView.findViewById(R.id.btnRemoveRejected);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_livraison,
                        parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder, int position) {
        Livraison lv = items.get(position);

        // Valeurs avec protection null
        String nomClient  = lv.getNomclt()     != null
                ? lv.getNomclt()     : "Client inconnu";
        String tel        = lv.getTelclt()     != null
                ? lv.getTelclt()     : "N/A";
        String date       = lv.getDateliv()    != null
                ? lv.getDateliv()    : "—";
        String nomLivreur = lv.getNompers()    != null
                ? lv.getNompers()    : "";
        String modepay    = lv.getModepay()    != null
                ? lv.getModepay()    : "—";
        String etat       = lv.getEtatliv()    != null
                ? lv.getEtatliv()    : "En cours";
        String remarque   = lv.getRemarques()  != null
                ? lv.getRemarques().trim()   : "";
        double montant    = lv.getMontant();

        // Ligne 1 : Numéro + client
        holder.tvCommande.setText(
                "Cde #" + lv.getNocde() + "  —  " + nomClient);

        // Ligne 2 : Adresse complète
        String adresse = lv.getAdresseComplete();
        holder.tvAdresse.setText(adresse);

        // Ligne 3 : Téléphone
        holder.tvTelephone.setText(tel);

        // Ligne 4 : Date + Montant
        holder.tvDate.setText(date);
        holder.tvMontant.setText(
                montant > 0
                        ? String.format("%.2f DT", montant)
                        : "");

        // Ligne 5 : Livreur (visible seulement côté contrôleur)
        if (afficherLivreur && !nomLivreur.isEmpty()) {
            holder.layoutLivreur.setVisibility(View.VISIBLE);
            holder.tvLivreur.setText("Livreur : " + nomLivreur);
        } else {
            holder.layoutLivreur.setVisibility(View.GONE);
        }

        // Buttons layout (Assigner + Rejeter)
        if (holder.layoutButtonsActions != null) {
            boolean showActions = afficherActions && afficherLivreur && !isRejectedStatus(etat);
            holder.layoutButtonsActions.setVisibility(showActions ? View.VISIBLE : View.GONE);
        }

        if (holder.btnAssignerLivreur != null) {
            if (afficherActions && afficherLivreur && nomLivreur.isEmpty() && !isRejectedStatus(etat)) {
                holder.btnAssignerLivreur.setVisibility(View.VISIBLE);
                holder.btnAssignerLivreur.setOnClickListener(v -> {
                    if (onAssignClick != null) {
                        onAssignClick.onClick(lv.getNocde());
                    }
                });
            } else {
                holder.btnAssignerLivreur.setVisibility(View.GONE);
            }
        }

        if (holder.btnRejeterLivraison != null) {
            if (afficherActions && afficherLivreur && !isRejectedStatus(etat)) {
                holder.btnRejeterLivraison.setVisibility(View.VISIBLE);
                holder.btnRejeterLivraison.setOnClickListener(v -> {
                    if (onRejectClick != null) {
                        onRejectClick.onClick(lv.getNocde());
                    }
                });
            } else {
                holder.btnRejeterLivraison.setVisibility(View.GONE);
            }
        }

        if (holder.btnRemoveRejected != null) {
            boolean showRemove = afficherActions && isRejectedStatus(etat);
            holder.btnRemoveRejected.setVisibility(showRemove ? View.VISIBLE : View.GONE);
            if (showRemove) {
                holder.btnRemoveRejected.setOnClickListener(v -> {
                    if (onRemoveRejectedClick != null) {
                        onRemoveRejectedClick.onClick(lv.getNocde());
                    }
                });
            }
        }

        // Ligne 6 : Mode de paiement
        holder.tvModepay.setText(
                "Paiement : " + modepay);

        // Badge état (admin uniquement)
        if (afficherEtat) {
            holder.tvEtat.setVisibility(View.VISIBLE);
            styliserBadge(holder.tvEtat, etat);
        } else {
            holder.tvEtat.setVisibility(View.GONE);
        }

        // Remarque en cas de problème
        boolean estProbleme = isProblemStatus(etat);
        if (holder.tvRemarque != null) {
            if (estProbleme && !remarque.isEmpty()) {
                holder.tvRemarque.setVisibility(View.VISIBLE);
                holder.tvRemarque.setText("Raison : " + remarque);
            } else {
                holder.tvRemarque.setVisibility(View.GONE);
            }
        }

        // Clic sur la carte (sauf si click sur les boutons)
        holder.itemView.setOnClickListener(v -> {
            if (holder.layoutButtonsActions == null || holder.layoutButtonsActions.getVisibility() != View.VISIBLE) {
                listener.onClick(lv);
            }
        });
    }

    private void styliserBadge(TextView badge, String etat) {
        String normalized = normalizeEtat(etat);
        badge.setText(formatEtatLabel(etat));

        switch (normalized) {
            case "livre":
            case "livree":
                badge.setBackgroundColor(
                        Color.parseColor("#D1FAE5"));
                badge.setTextColor(
                        Color.parseColor("#065F46"));
                break;
            case "non livré":
            case "non livre":
            case "erreur":
            case "error":
            case "en_attente_retour":
            case "en attente retour":
            case "retour en attente depot":
            case "retour en attente dépôt":
            case "pending_return":
            case "retour_confirme":
            case "retour confirme":
            case "returned":
            case "retourne depot":
            case "retourné dépôt":
                badge.setBackgroundColor(
                        Color.parseColor("#FEE2E2"));
                badge.setTextColor(
                        Color.parseColor("#991B1B"));
                break;
            case "reporté":
            case "reporte":
                badge.setBackgroundColor(
                        Color.parseColor("#EDE9FE"));
                badge.setTextColor(
                        Color.parseColor("#5B21B6"));
                break;
            default: // En cours
                badge.setBackgroundColor(
                        Color.parseColor("#FEF3C7"));
                badge.setTextColor(
                        Color.parseColor("#92400E"));
                break;
        }
    }

    private boolean isProblemStatus(String etat) {
        if (etat == null) return false;
        String normalized = normalizeEtat(etat);
        return normalized.equals("non livre")
                || normalized.equals("reporte")
                || normalized.equals("erreur")
                || normalized.equals("error")
                || normalized.equals("en_attente_retour")
                || normalized.equals("en attente retour")
                || normalized.equals("retour en attente depot")
                || normalized.equals("returned")
                || normalized.equals("retour_confirme")
                || normalized.equals("retour confirme")
                || normalized.equals("retourne depot");
    }

    private boolean isRejectedStatus(String etat) {
        if (etat == null) return false;
        String normalized = normalizeEtat(etat);
        return normalized.equals("rejete")
                || normalized.equals("rejetee")
                || normalized.equals("rejeté");
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public void updateData(List<Livraison> newItems) {
        if (newItems != null) {
            this.items = newItems;
            notifyDataSetChanged();
        }
    }
}