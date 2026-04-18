package com.example.supervisionlivraisons.livreur;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.ConversationRequest;
import com.example.supervisionlivraisons.models.ConversationResponse;
import com.example.supervisionlivraisons.utils.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MessagesControleurFragment extends Fragment {

    private LinearLayout layoutMessages;
    private ScrollView scrollMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private Button     btnActualiser;
    private ApiService api;
    private SessionManager session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(
                R.layout.fragment_messages_controleur,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutMessages = view.findViewById(R.id.layoutMessages);
        scrollMessages = view.findViewById(R.id.scrollMessages);
        etMessage = view.findViewById(R.id.etMessage);
        btnSend = view.findViewById(R.id.btnSend);
        btnActualiser = view.findViewById(R.id.btnActualiser);

        session = new SessionManager(requireContext());

        api = RetrofitClient.getInstance(requireContext())
                .create(ApiService.class);

        chargerMessages();

        btnActualiser.setOnClickListener(v -> chargerMessages());

        btnSend.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.isEmpty()) {
                return;
            }
            handleSendMessage(text);
        });
    }

    private void chargerMessages() {
        if (!isAdded() || getContext() == null) return;
        afficherTexteEtat("Chargement...");

        api.getConversation(session.getUserId())
                .enqueue(new Callback<ConversationResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<ConversationResponse> call,
                            @NonNull Response<ConversationResponse> r) {

                        if (!isAdded() || getContext() == null) return;

                        if (r.isSuccessful() && r.body() != null
                                && r.body().getMessages() != null) {
                            List<ConversationResponse.MessageItem> messages =
                                    r.body().getMessages();

                            layoutMessages.removeAllViews();

                            if (messages.isEmpty()) {
                                afficherTexteEtat("Aucun message du contrôleur.");
                                return;
                            }

                            int currentUserId = session.getUserId();

                            for (ConversationResponse.MessageItem msg : messages) {
                                boolean isMe = msg.getSenderId() == currentUserId;
                                ajouterMessageBubble(
                                        msg.getMessage(),
                                        formatDate(msg.getDateMsg()),
                                        isMe
                                );
                            }

                            scrollToBottom();

                        } else {
                            afficherTexteEtat("Erreur : " + r.code());
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<ConversationResponse> call,
                            @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) return;
                        afficherTexteEtat("Erreur : " + t.getMessage());
                    }
                });
    }

    private void afficherTexteEtat(String text) {
        if (!isAdded() || getContext() == null) {
            return;
        }
        layoutMessages.removeAllViews();

        TextView tvEtat = new TextView(requireContext());
        tvEtat.setText(text);
        tvEtat.setTextColor(Color.parseColor("#64748B"));
        tvEtat.setTextSize(14f);
        tvEtat.setPadding(dp(12), dp(12), dp(12), dp(12));

        layoutMessages.addView(tvEtat);
    }

    private void ajouterMessageBubble(String message, String date, boolean isMe) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(isMe ? Gravity.END : Gravity.START);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(rowParams);

        TextView bubble = new TextView(requireContext());
        bubble.setText(message);
        bubble.setTextSize(15f);
        bubble.setLineSpacing(0f, 1.2f);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.75f));
        bubble.setTextColor(isMe ? Color.WHITE : Color.parseColor("#111827"));

        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setShape(GradientDrawable.RECTANGLE);
        bubbleBg.setCornerRadius(dp(16));
        bubbleBg.setColor(isMe ? Color.parseColor("#E67E22") : Color.parseColor("#EEF2F7"));
        bubble.setBackground(bubbleBg);

        TextView meta = new TextView(requireContext());
        String icon = isMe ? "↗ " : "📢 ";
        meta.setText(icon + date);
        meta.setTextSize(11f);
        meta.setTypeface(Typeface.DEFAULT_BOLD);
        meta.setTextColor(Color.parseColor("#94A3B8"));

        LinearLayout.LayoutParams metaParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        metaParams.setMargins(dp(6), dp(4), dp(6), 0);
        meta.setLayoutParams(metaParams);

        row.addView(bubble);
        row.addView(meta);
        layoutMessages.addView(row);
    }

    private void scrollToBottom() {
        if (!isAdded() || getContext() == null) {
            return;
        }
        scrollMessages.post(() -> scrollMessages.fullScroll(View.FOCUS_DOWN));
    }

    private String formatDate(String rawDate) {
        if (rawDate == null || rawDate.isEmpty()) {
            return "";
        }
        return rawDate.replace("T", " ").replace(".000Z", "");
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }

    private void handleSendMessage(String text) {
        if (!isAdded() || getContext() == null) {
            return;
        }

        btnSend.setEnabled(false);
        ConversationRequest request = new ConversationRequest(text);

        api.envoyerConversation(session.getUserId(), request)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call,
                                           @NonNull Response<Void> response) {
                        if (!isAdded() || getContext() == null) {
                            return;
                        }
                        btnSend.setEnabled(true);

                        if (response.isSuccessful()) {
                            etMessage.setText("");
                            chargerMessages();
                        } else {
                            Toast.makeText(getContext(),
                                    "Échec envoi : " + response.code(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call,
                                          @NonNull Throwable t) {
                        if (!isAdded() || getContext() == null) {
                            return;
                        }
                        btnSend.setEnabled(true);
                        Toast.makeText(getContext(),
                                "Erreur envoi : " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

}