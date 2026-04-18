package com.example.supervisionlivraisons;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.fragment.NavHostFragment;

import com.example.supervisionlivraisons.auth.LoginActivity;
import com.example.supervisionlivraisons.utils.SessionManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SessionManager session = new SessionManager(this);

        // Si pas connecté → retourner à LoginActivity
        if (!session.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Récupérer le NavHostFragment
        NavHostFragment navHost = (NavHostFragment)
                getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);

        if (navHost == null) return;

        NavController navController = navHost.getNavController();

        // Choisir le bon écran de départ selon le rôle
        NavGraph graph = navController.getNavInflater()
                .inflate(R.navigation.nav_graph);

        String role = session.getRole();

        if ("Controleur".equals(role)) {
            // Start in the global admin shell so the hamburger menu/drawer
            // is always present on all admin screens.
            graph.setStartDestination(R.id.adminShellFragment);
        } else {
            graph.setStartDestination(R.id.mesLivraisonsFragment);
        }

        navController.setGraph(graph);
    }
}