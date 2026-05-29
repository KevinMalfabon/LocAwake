package com.cloudecode.locawake;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;


import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.cloudecode.locawake.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private androidx.appcompat.app.AlertDialog permissionDialog;
    private boolean isWelcomeOverlayFinished = false;
    private boolean isReturningFromSettings = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Precargar motor nativo de Google Maps (GL Renderer) en segundo plano
        // Esto acelera la inflación del MapFragment al instanciar todas las dependencias antes de que el usuario cambie de pestaña.
        new Thread(() -> {
            try {
                com.google.android.gms.maps.MapsInitializer.initialize(
                        getApplicationContext(),
                        com.google.android.gms.maps.MapsInitializer.Renderer.LATEST,
                        null
                );
            } catch (Exception e) {
                // Ignore
            }
        }).start();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Manejador del Velo de Bienvenida (Overlay Flotante)
        // Oculta la inicialización arquitectónica pesada durante 2 segundos y luego destapa la App.
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (binding != null && binding.welcomeOverlay != null) {
                binding.welcomeOverlay.animate()
                        .alpha(0f)
                        .setDuration(600)
                        .withEndAction(() -> {
                            if (binding != null && binding.welcomeOverlay != null) {
                                binding.welcomeOverlay.setVisibility(android.view.View.GONE);
                                isWelcomeOverlayFinished = true;
                                checkLocationPermissions();
                            }
                        })
                        .start();
            }
        }, 2000);

        BottomNavigationView navView = findViewById(R.id.nav_view);

        androidx.appcompat.widget.Toolbar toolbar = binding.toolbar;
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_home, R.id.navigation_dashboard, R.id.navigation_notifications)
                .build();
                
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_activity_main);
                
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.navView, navController);
            
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isWelcomeOverlayFinished) {
            if (isReturningFromSettings) {
                isReturningFromSettings = false;
                if (permissionDialog != null && permissionDialog.isShowing()) {
                    permissionDialog.dismiss();
                }
            }
            checkLocationPermissions();
        }
    }

    private void checkLocationPermissions() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }

        boolean hasForegroundLocation = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!hasForegroundLocation) {
            requestForegroundPermission();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            boolean hasBackgroundLocation = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

            if (!hasBackgroundLocation) {
                // Si no tiene permiso de segundo plano, mostramos un diálogo explicativo obligatorio
                showPermissionExplanationDialog();
            }
        }
    }

    private void requestForegroundPermission() {
        androidx.core.app.ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                101);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            boolean granted = false;
            if (grantResults.length > 0) {
                granted = true;
                for (int result : grantResults) {
                    if (result != PackageManager.PERMISSION_GRANTED) {
                        granted = false;
                        break;
                    }
                }
            }

            if (granted) {
                checkLocationPermissions();
            } else {
                showForegroundPermissionExplanationDialog();
            }
        }
    }

    private void showForegroundPermissionExplanationDialog() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }
        permissionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de Ubicación Requerido")
                .setMessage("LocAwake necesita el permiso de ubicación para funcionar y poder avisarte cuando llegues a tu destino.\n\nPor favor, otorga el permiso de ubicación en la pantalla de Ajustes.")
                .setCancelable(false) // No puede quitar el diálogo tocando fuera
                .setPositiveButton("Configurar", (dialog, which) -> {
                    isReturningFromSettings = true;
                    // Esto abre la configuración de la app directamente
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    Uri uri = Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNegativeButton("Salir", (dialog, which) -> finish()) // Si niega, cerramos la app
                .show();
    }

    private void showPermissionExplanationDialog() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }
        permissionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de Ubicación Siempre Activo")
                .setMessage("LocAwake necesita acceder a tu ubicación 'Todo el tiempo' para que la alarma suene aunque tengas el móvil bloqueado o la app cerrada.\n\nEn la siguiente pantalla, selecciona 'Permitir todo el tiempo'.")
                .setCancelable(false) // No puede quitar el diálogo tocando fuera
                .setPositiveButton("Configurar", (dialog, which) -> {
                    isReturningFromSettings = true;
                    // Esto abre la configuración de la app directamente
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    Uri uri = Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNegativeButton("Salir", (dialog, which) -> finish()) // Si niega, cerramos la app
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Displaying the menu
        getMenuInflater().inflate(R.menu.top_right_menu, menu);

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_help) {
            startActivity(new Intent(this, HelpActivity.class));
            return true;
        } else if (id == R.id.action_about) {

        }

        return super.onOptionsItemSelected(item);
    }

}