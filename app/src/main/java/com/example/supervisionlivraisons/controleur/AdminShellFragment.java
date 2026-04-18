package com.example.supervisionlivraisons.controleur;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.supervisionlivraisons.R;
import com.example.supervisionlivraisons.api.ApiService;
import com.example.supervisionlivraisons.api.RetrofitClient;
import com.example.supervisionlivraisons.models.AdminNotificationStatus;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminShellFragment extends Fragment {

    private DrawerLayout drawerLayout;
    private FrameLayout btnGlobalMenu;
    private LinearLayout btnShellMessages;
    private TextView tvShellTitle;
    private TextView tvGlobalMenuBadge;
    private TextView tvDrawerMessagerieBadge;
    private TextView tvDrawerRetoursBadge;
    private ApiService api;
    private boolean notificationErrorShown;
    private OnBackPressedCallback backPressedCallback;

    private LinearLayout drawerIndex;
    private LinearLayout drawerScan;
    private LinearLayout drawerEquipe;
    private LinearLayout drawerProfil;
    private LinearLayout drawerLivraisons;
    private LinearLayout drawerMessagerie;
    private LinearLayout drawerRetours;

    private TextView tvDrawerIndex;
    private TextView tvDrawerScan;
    private TextView tvDrawerEquipe;
    private TextView tvDrawerProfil;
    private TextView tvDrawerLivraisons;
    private TextView tvDrawerMessagerie;
    private TextView tvDrawerRetours;

    private final Map<Integer, DrawerItem> routeMap = new LinkedHashMap<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_shell, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        drawerLayout = view.findViewById(R.id.adminDrawerLayout);
        btnGlobalMenu = view.findViewById(R.id.btnGlobalMenu);
        btnShellMessages = view.findViewById(R.id.btnShellMessages);
        tvShellTitle = view.findViewById(R.id.tvShellTitle);
        tvGlobalMenuBadge = view.findViewById(R.id.tvGlobalMenuBadge);

        drawerIndex = view.findViewById(R.id.drawerIndex);
        drawerScan = view.findViewById(R.id.drawerScan);
        drawerEquipe = view.findViewById(R.id.drawerEquipe);
        drawerProfil = view.findViewById(R.id.drawerProfil);
        drawerLivraisons = view.findViewById(R.id.drawerLivraisons);
        drawerMessagerie = view.findViewById(R.id.drawerMessagerie);
        drawerRetours = view.findViewById(R.id.drawerRetours);

        tvDrawerIndex = view.findViewById(R.id.tvDrawerIndex);
        tvDrawerScan = view.findViewById(R.id.tvDrawerScan);
        tvDrawerEquipe = view.findViewById(R.id.tvDrawerEquipe);
        tvDrawerProfil = view.findViewById(R.id.tvDrawerProfil);
        tvDrawerLivraisons = view.findViewById(R.id.tvDrawerLivraisons);
        tvDrawerMessagerie = view.findViewById(R.id.tvDrawerMessagerie);
        tvDrawerRetours = view.findViewById(R.id.tvDrawerRetours);
        tvDrawerMessagerieBadge = view.findViewById(R.id.tvDrawerMessagerieBadge);
        tvDrawerRetoursBadge = view.findViewById(R.id.tvDrawerRetoursBadge);

        api = RetrofitClient.getInstance(requireContext()).create(ApiService.class);

        NavHostFragment host = (NavHostFragment) getChildFragmentManager()
                .findFragmentById(R.id.adminNavHost);
        if (host == null) {
            host = NavHostFragment.create(R.navigation.admin_nav_graph);
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.adminNavHost, host)
                    .setPrimaryNavigationFragment(host)
                    .commitNow();
        }
        NavController adminNav = host.getNavController();
        if (adminNav.getCurrentDestination() == null) {
            adminNav.setGraph(R.navigation.admin_nav_graph);
        }

        setupBackPressed(adminNav);

        // Migrated navigation map: old bottom bar items now use global drawer entries.
        routeMap.put(R.id.dashboardFragment,
                new DrawerItem(drawerIndex, tvDrawerIndex, "Index"));
        routeMap.put(R.id.scannerFragment,
                new DrawerItem(drawerScan, tvDrawerScan, "Scan"));
        routeMap.put(R.id.rechercheFragment,
                new DrawerItem(drawerEquipe, tvDrawerEquipe, "Equipe"));
        routeMap.put(R.id.profilFragment,
                new DrawerItem(drawerProfil, tvDrawerProfil, "Profil"));
        routeMap.put(R.id.livraisonsJourFragment,
                new DrawerItem(drawerLivraisons, tvDrawerLivraisons, "Livraisons"));
        routeMap.put(R.id.messagerieFragment,
                new DrawerItem(drawerMessagerie, tvDrawerMessagerie, "Messagerie"));
        routeMap.put(R.id.retoursEnAttenteFragment,
            new DrawerItem(drawerRetours, tvDrawerRetours, "Retours"));

        btnGlobalMenu.setOnClickListener(v -> toggleDrawer());
        btnShellMessages.setOnClickListener(v -> navigateTo(adminNav, R.id.messagerieFragment));

        drawerIndex.setOnClickListener(v -> navigateTo(adminNav, R.id.dashboardFragment));
        drawerScan.setOnClickListener(v -> navigateTo(adminNav, R.id.scannerFragment));
        drawerEquipe.setOnClickListener(v -> navigateTo(adminNav, R.id.rechercheFragment));
        drawerProfil.setOnClickListener(v -> navigateTo(adminNav, R.id.profilFragment));
        drawerLivraisons.setOnClickListener(v -> navigateTo(adminNav, R.id.livraisonsJourFragment));
        drawerMessagerie.setOnClickListener(v -> navigateTo(adminNav, R.id.messagerieFragment));
        drawerRetours.setOnClickListener(v -> navigateTo(adminNav, R.id.retoursEnAttenteFragment));

        adminNav.addOnDestinationChangedListener((controller, destination, arguments) -> {
            updateActiveItem(destination.getId());
            refreshNotificationBadges();
        });

        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                tvGlobalMenuBadge.setVisibility(View.GONE);
                refreshNotificationBadges();
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                refreshNotificationBadges();
            }
        });

        getParentFragmentManager().setFragmentResultListener(
                "admin_notifications_changed",
                getViewLifecycleOwner(),
                (requestKey, result) -> refreshNotificationBadges()
        );

        updateActiveItem(adminNav.getCurrentDestination() != null
                ? adminNav.getCurrentDestination().getId()
                : R.id.dashboardFragment);

        refreshNotificationBadges();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (backPressedCallback != null) {
            backPressedCallback.remove();
            backPressedCallback = null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshNotificationBadges();
    }

    private void toggleDrawer() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            drawerLayout.openDrawer(GravityCompat.START);
        }
    }

    private void setupBackPressed(NavController adminNav) {
        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    return;
                }

                if (adminNav.popBackStack()) {
                    return;
                }

                if (adminNav.getCurrentDestination() != null
                        && adminNav.getCurrentDestination().getId() != R.id.dashboardFragment) {
                    adminNav.navigate(R.id.dashboardFragment);
                    return;
                }

                setEnabled(false);
                requireActivity().getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        };

        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), backPressedCallback);
    }

    private void navigateTo(NavController navController, int destinationId) {
        if (navController.getCurrentDestination() == null
                || navController.getCurrentDestination().getId() != destinationId) {
            navController.navigate(destinationId);
        }

        if (destinationId == R.id.messagerieFragment) {
            clearAdminMessagesNotifications();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
    }

    private void refreshNotificationBadges() {
        api.getAdminNotificationStatus().enqueue(new Callback<AdminNotificationStatus>() {
            @Override
            public void onResponse(@NonNull Call<AdminNotificationStatus> call,
                                   @NonNull Response<AdminNotificationStatus> response) {
                if (!isAdded() || getContext() == null) {
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    renderBadges(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<AdminNotificationStatus> call,
                                  @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                if (!notificationErrorShown) {
                    notificationErrorShown = true;
                    Toast.makeText(getContext(), "Impossible de charger les badges", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void clearAdminMessagesNotifications() {
        api.clearAdminMessageNotifications().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call,
                                   @NonNull Response<Map<String, Object>> response) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                refreshNotificationBadges();
                getParentFragmentManager().setFragmentResult(
                        "admin_notifications_changed",
                        new Bundle()
                );
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call,
                                  @NonNull Throwable t) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                Toast.makeText(getContext(), "Impossible de nettoyer les badges messages", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderBadges(AdminNotificationStatus status) {
        updateBadgeView(tvGlobalMenuBadge, status.getGlobalBadgeCount());
        updateBadgeView(tvDrawerMessagerieBadge, status.getUnreadMessagesCount());
        updateBadgeView(tvDrawerRetoursBadge, status.getTotalNewRetoursCount());
    }

    private void updateBadgeView(TextView badgeView, int count) {
        if (count <= 0) {
            badgeView.setVisibility(View.GONE);
            return;
        }

        String label = count > 99 ? "99+" : String.format(Locale.US, "%d", count);
        badgeView.setText(label);
        badgeView.setVisibility(View.VISIBLE);
    }

    private void updateActiveItem(int destinationId) {
        int activeBackground = R.drawable.bg_drawer_active_item;
        int inactiveBackground = R.drawable.bg_drawer_item;
        int activeTextColor = ContextCompat.getColor(requireContext(), R.color.semantic_blue);
        int inactiveTextColor = ContextCompat.getColor(requireContext(), R.color.text_strong);

        String title = "Index";
        for (Map.Entry<Integer, DrawerItem> entry : routeMap.entrySet()) {
            boolean active = entry.getKey() == destinationId;
            DrawerItem item = entry.getValue();
            item.container.setBackgroundResource(active ? activeBackground : inactiveBackground);
            item.label.setTextColor(active ? activeTextColor : inactiveTextColor);
            item.label.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            if (active) {
                title = item.title;
            }
        }
        tvShellTitle.setText(title);
    }

    private static class DrawerItem {
        final LinearLayout container;
        final TextView label;
        final String title;

        DrawerItem(LinearLayout container, TextView label, String title) {
            this.container = container;
            this.label = label;
            this.title = title;
        }
    }
}
