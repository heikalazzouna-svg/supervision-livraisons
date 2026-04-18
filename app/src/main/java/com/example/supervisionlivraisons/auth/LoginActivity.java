package com.example.supervisionlivraisons.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.NonNull;

import com.example.supervisionlivraisons.MainActivity;
import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.LoginRequest;
import com.example.supervisionlivraisons.models.LoginResponse;
import com.example.supervisionlivraisons.utils.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText    etEmail;
    private EditText    etPassword;
    private Button      btnLogin;
    private ProgressBar progressBar;
    private SessionManager session;
    private ApiService     apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // ✅ etEmail au lieu de etLogin
        etEmail     = findViewById(R.id.etEmail);
        etPassword  = findViewById(R.id.etPassword);
        btnLogin    = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        session    = new SessionManager(this);
        apiService = RetrofitClient.getInstance(this)
                .create(ApiService.class);

        if (session.isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        btnLogin.setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // ✅ Validation email
        if (email.isEmpty()) {
            etEmail.setError("Email requis");
            etEmail.requestFocus();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            etEmail.setError("Email invalide");
            etEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Mot de passe requis");
            etPassword.requestFocus();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnLogin.setEnabled(false);

        // ✅ LoginRequest avec email
        apiService.login(new LoginRequest(email, password))
                .enqueue(new Callback<LoginResponse>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<LoginResponse> call,
                            @NonNull Response<LoginResponse> response) {

                        progressBar.setVisibility(View.GONE);
                        btnLogin.setEnabled(true);

                        if (response.isSuccessful()
                                && response.body() != null) {
                            LoginResponse body = response.body();
                            session.saveToken(body.getToken());
                            session.saveRole(body.getUser().getRole());
                            session.saveUserId(body.getUser().getId());
                            // ✅ Sauvegarder l'email
                            session.saveEmail(body.getUser().getEmail());
                            session.saveNom(body.getUser().getNom());
                            startActivity(new Intent(
                                    LoginActivity.this,
                                    MainActivity.class));
                            finish();
                        } else {
                            Toast.makeText(LoginActivity.this,
                                    "Email ou mot de passe incorrect",
                                    Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<LoginResponse> call,
                            @NonNull Throwable t) {
                        progressBar.setVisibility(View.GONE);
                        btnLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this,
                                "Erreur réseau : " + t.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}