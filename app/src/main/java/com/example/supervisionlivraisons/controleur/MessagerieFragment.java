package com.example.supervisionlivraisons.controleur;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.Conversation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MessagerieFragment extends Fragment {

    private LinearLayout layoutConversations;
    private TextView     tvNbConversations;
    private EditText     etRecherche;
    private ApiService   api;
    private List<Conversation> toutesConversations = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_messagerie, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutConversations = view.findViewById(R.id.layoutConversations);
        tvNbConversations   = view.findViewById(R.id.tvNbConversations);
        etRecherche         = view.findViewById(R.id.etRecherche);

        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);

        clearNotificationsOnOpen();
        chargerConversations();

        // Recherche en temps réel
        etRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                filtrerConversations(s.toString().trim().toLowerCase());
            }
        });
    }

    private void chargerConversations() {
        api.getConversations().enqueue(new Callback<List<Conversation>>() {
            @Override
            public void onResponse(@NonNull Call<List<Conversation>> call, @NonNull Response<List<Conversation>> r) {
                if (!isAdded() || getContext() == null) return;

                if (r.isSuccessful() && r.body() != null) {
                    toutesConversations = r.body();
                    afficherConversations(toutesConversations);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Conversation>> call, @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), "Erreur : " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void clearNotificationsOnOpen() {
        api.clearAdminMessageNotifications().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call,
                                   @NonNull Response<Map<String, Object>> response) {
                if (!isAdded()) {
                    return;
                }
                getParentFragmentManager().setFragmentResult(
                        "admin_notifications_changed",
                        new Bundle()
                );
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call,
                                  @NonNull Throwable t) {
                // Silent: conversation loading can continue even if clear call fails.
            }
        });
    }

    private void filtrerConversations(String query) {
        if (query.isEmpty()) {
            afficherConversations(toutesConversations);
            return;
        }
        List<Conversation> filtered = new ArrayList<>();
        for (Conversation c : toutesConversations) {
            if (c.getNom().toLowerCase().contains(query)
                    || c.getPrenom().toLowerCase().contains(query)
                    || c.getDernierMsg().toLowerCase().contains(query)) {
                filtered.add(c);
            }
        }
        afficherConversations(filtered);
    }

    private void afficherConversations(List<Conversation> conversations) {
        if (!isAdded() || getContext() == null) return;

        layoutConversations.removeAllViews();
        tvNbConversations.setText(conversations.size() + " conversations");

        String[] bgColors = { "#7C3AED", "#10B981", "#3B82F6", "#F59E0B", "#EF4444" };

        int i = 0;
        for (Conversation conv : conversations) {

            String nom = conv.getNom();
            String[] parts = nom.trim().split(" ");
            String initiales = parts[0].substring(0, 1).toUpperCase();
            if (parts.length > 1) {
                initiales += parts[1].substring(0, 1).toUpperCase();
            } else if (nom.length() > 1) {
                initiales += nom.substring(1, 2).toUpperCase();
            }

            String bgColor = bgColors[i % bgColors.length];

            // Créer la ligne de conversation
            LinearLayout item = new LinearLayout(requireContext());
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setBackgroundColor(Color.WHITE);
            item.setPadding(20, 16, 20, 16);
            item.setGravity(android.view.Gravity.CENTER_VERTICAL);
            item.setClickable(true);
            item.setFocusable(true);

            LinearLayout.LayoutParams itemP = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            item.setLayoutParams(itemP);

            // Avatar avec point vert et badge
            FrameLayout avatarFrame = createAvatarFrame(initiales, bgColor, true, conv.getNonLus());

            // Infos conversation
            LinearLayout infos = new LinearLayout(requireContext());
            infos.setOrientation(LinearLayout.VERTICAL);
            infos.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            infos.setPadding(14, 0, 14, 0);

            TextView tvNom = new TextView(requireContext());
            tvNom.setText(conv.getNom() + " " + conv.getPrenom());
            tvNom.setTextSize(15f);
            tvNom.setTypeface(null, Typeface.BOLD);
            tvNom.setTextColor(Color.parseColor("#0F172A"));

            TextView tvMsg = new TextView(requireContext());
            String msg = conv.getDernierMsg();
            tvMsg.setText(msg.length() > 50 ? msg.substring(0, 50) + "..." : msg);
            tvMsg.setTextSize(13f);
            tvMsg.setTextColor(conv.getNonLus() > 0 ? Color.parseColor("#0F172A") : Color.parseColor("#64748B"));
            tvMsg.setTypeface(null, conv.getNonLus() > 0 ? Typeface.BOLD : Typeface.NORMAL);

            infos.addView(tvNom);
            infos.addView(tvMsg);

            // Date + chevron
            LinearLayout right = new LinearLayout(requireContext());
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(android.view.Gravity.END | android.view.Gravity.CENTER_VERTICAL);

            TextView tvDate = new TextView(requireContext());
            String date = conv.getDateMsg() != null && conv.getDateMsg().length() >= 10
                    ? conv.getDateMsg().substring(8, 10) : "—";
            tvDate.setText(date);
            tvDate.setTextSize(12f);
            tvDate.setTextColor(Color.parseColor("#94A3B8"));

            TextView tvChevron = new TextView(requireContext());
            tvChevron.setText("›");
            tvChevron.setTextSize(20f);
            tvChevron.setTextColor(Color.parseColor("#CBD5E1"));

            right.addView(tvDate);
            right.addView(tvChevron);

            // Assembler
            item.addView(avatarFrame);
            item.addView(infos);
            item.addView(right);

            // Séparateur
            View separateur = new View(requireContext());
            separateur.setBackgroundColor(Color.parseColor("#F1F5F9"));
            LinearLayout.LayoutParams sepP = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
            sepP.setMarginStart(150);
            separateur.setLayoutParams(sepP);

            // Clic → ouvrir conversation
            final int livreurId = conv.getLivreurId();
            final String nomLivreur = conv.getNom() + " " + conv.getPrenom();
            item.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putInt("livreurId", livreurId);
                args.putString("nomLivreur", nomLivreur);
                Navigation.findNavController(v).navigate(R.id.to_conversation, args);
            });

            layoutConversations.addView(item);
            layoutConversations.addView(separateur);
            i++;
        }
    }

    // Méthode unifiée pour créer l'avatar, le point de connexion et le badge
    private FrameLayout createAvatarFrame(String initiales, String bgColor, boolean isOnline, int nonLus) {
        FrameLayout frame = new FrameLayout(requireContext());

        // Conversion en pixels pour une bonne taille sur tous les écrans
        float density = getResources().getDisplayMetrics().density;
        int sizePx = (int) (52 * density);

        FrameLayout.LayoutParams frameLp = new FrameLayout.LayoutParams(sizePx, sizePx);
        frameLp.setMarginEnd((int) (8 * density));
        frame.setLayoutParams(frameLp);

        // Cercle de fond avec la lettre
        TextView tvAvatar = new TextView(requireContext());
        FrameLayout.LayoutParams avatarLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        tvAvatar.setLayoutParams(avatarLp);
        tvAvatar.setText(initiales);
        tvAvatar.setTextColor(Color.WHITE);
        tvAvatar.setTextSize(18f);
        tvAvatar.setTypeface(null, Typeface.BOLD);
        tvAvatar.setGravity(android.view.Gravity.CENTER);

        // Dessiner le fond rond
        GradientDrawable bgShape = new GradientDrawable();
        bgShape.setShape(GradientDrawable.OVAL);
        try {
            bgShape.setColor(Color.parseColor(bgColor));
        } catch (Exception e) {
            bgShape.setColor(Color.GRAY);
        }
        tvAvatar.setBackground(bgShape);

        frame.addView(tvAvatar);

        // Point vert si online
        if (isOnline) {
            View point = new View(requireContext());
            int pointSize = (int) (14 * density);
            FrameLayout.LayoutParams pointLp = new FrameLayout.LayoutParams(pointSize, pointSize);
            pointLp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
            point.setLayoutParams(pointLp);

            // Point vert avec bordure blanche
            GradientDrawable dotShape = new GradientDrawable();
            dotShape.setShape(GradientDrawable.OVAL);
            dotShape.setColor(Color.parseColor("#10B981"));
            dotShape.setStroke((int)(2 * density), Color.WHITE);
            point.setBackground(dotShape);

            frame.addView(point);
        }

        // Badge rouge non lus
        if (nonLus > 0) {
            TextView badge = new TextView(requireContext());
            badge.setText(String.valueOf(nonLus));
            badge.setTextSize(10f);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(Color.WHITE);
            badge.setGravity(android.view.Gravity.CENTER);

            int badgeSize = (int) (20 * density);
            FrameLayout.LayoutParams badgeP = new FrameLayout.LayoutParams(badgeSize, badgeSize);
            badgeP.gravity = android.view.Gravity.TOP | android.view.Gravity.END;
            badge.setLayoutParams(badgeP);

            // Fond rouge du badge
            GradientDrawable badgeShape = new GradientDrawable();
            badgeShape.setShape(GradientDrawable.OVAL);
            badgeShape.setColor(Color.parseColor("#EF4444")); // Rouge
            badge.setBackground(badgeShape);

            frame.addView(badge);
        }

        return frame;
    }
}