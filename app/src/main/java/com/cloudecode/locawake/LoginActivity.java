package com.cloudecode.locawake;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;


import androidx.appcompat.app.AppCompatActivity;

import com.cloudecode.locawake.databinding.ActivityLoginBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private androidx.appcompat.app.AlertDialog permissionDialog;
    private boolean isReturningFromSettings = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        binding.btnLogin.setOnClickListener(v -> iniciarSesion());
        binding.txtRegisterLink.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            irAMain();
        }
    }

    private void iniciarSesion() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        if (email.isEmpty()) {
            binding.tilEmail.setError("Ingresa tu correo");
            return;
        }
        binding.tilEmail.setError(null);

        if (password.isEmpty()) {
            binding.tilPassword.setError("Ingresa tu contraseña");
            return;
        }
        binding.tilPassword.setError(null);

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        descargarEspejoNubeYContinuar();
                    } else {
                        setLoading(false);
                        String msg = task.getException() != null
                                ? task.getException().getMessage()
                                : getString(R.string.login_error);

                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
    }

    private void descargarEspejoNubeYContinuar() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .collection("alarms")
                    .get()
                    .addOnCompleteListener(task -> {
                        setLoading(false);
                        if (task.isSuccessful() && task.getResult() != null) {
                            java.util.List<com.cloudecode.locawake.models.Alarm> remoteAlarms = new java.util.ArrayList<>();
                            for (com.google.firebase.firestore.QueryDocumentSnapshot doc : task.getResult()) {
                                try {
                                    Number idNum = (Number) doc.get("id");
                                    int id = idNum != null ? idNum.intValue() : 0;
                                    String name = doc.getString("name");
                                    Number latNum = (Number) doc.get("latitude");
                                    double lat = latNum != null ? latNum.doubleValue() : 0.0;
                                    Number lngNum = (Number) doc.get("longitude");
                                    double lng = lngNum != null ? lngNum.doubleValue() : 0.0;
                                    Number radNum = (Number) doc.get("radius");
                                    int radius = radNum != null ? radNum.intValue() : 0;
                                    Boolean activeObj = doc.getBoolean("isActive");
                                    boolean isActive = activeObj != null ? activeObj : false;
                                    String date = doc.getString("creationDate");
                                    
                                    remoteAlarms.add(new com.cloudecode.locawake.models.Alarm(id, name, lat, lng, radius, isActive, date));
                                } catch (Exception e) {
                                    // Ignorar documentos mal formados pre-existentes
                                }
                            }
                            // Inyectar a SQLite local
                            com.cloudecode.locawake.models.DatabaseHelper db = new com.cloudecode.locawake.models.DatabaseHelper(this);
                            db.wipeLocalAlarmsAndImport(remoteAlarms);
                            

                        }
                        
                        // Descargar perfil principal del usuario
                        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get().addOnSuccessListener(documentSnapshot -> {
                            if (documentSnapshot.exists()) {
                                Long themeMode = documentSnapshot.getLong("theme_mode");
                                if (themeMode != null) {
                                    getSharedPreferences("LocAwakePrefs", MODE_PRIVATE).edit().putInt("app_theme", themeMode.intValue()).apply();
                                    androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(themeMode.intValue());
                                }
                                String language = documentSnapshot.getString("language");
                                if (language != null) {
                                    getSharedPreferences("LocAwakePrefs", MODE_PRIVATE).edit().putString("app_language", language).apply();
                                    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(language));
                                } else {
                                    setLocationBasedLanguageFallback(user);
                                }
                            } else {
                                setLocationBasedLanguageFallback(user);
                            }
                            irAMain();
                        }).addOnFailureListener(e -> irAMain());
                        
                    });
        } else {
            setLoading(false);
            irAMain();
        }
    }

    private void irAMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLocationBasedLanguageFallback(FirebaseUser user) {
        String lang = java.util.Locale.getDefault().getLanguage();
        if (!lang.equals("es") && !lang.equals("en") && !lang.equals("fr") && !lang.equals("pt") && !lang.equals("uk")) {
            lang = "en";
        }
        getSharedPreferences("LocAwakePrefs", MODE_PRIVATE).edit().putString("app_language", lang).apply();
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(lang));
        
        if (user != null) {
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("language", lang);
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .set(data, com.google.firebase.firestore.SetOptions.merge());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isReturningFromSettings) {
            isReturningFromSettings = false;
            if (permissionDialog != null && permissionDialog.isShowing()) {
                permissionDialog.dismiss();
            }
        }
        checkLocationPermissions();
    }

    private void checkLocationPermissions() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }

        boolean hasForegroundLocation = androidx.core.content.ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;

        if (!hasForegroundLocation) {
            requestForegroundPermission();
            return;
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            boolean hasBackgroundLocation = androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;

            if (!hasBackgroundLocation) {
                showPermissionExplanationDialog();
            }
        }
    }

    private void requestForegroundPermission() {
        androidx.core.app.ActivityCompat.requestPermissions(this,
                new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION},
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
                    if (result != android.content.pm.PackageManager.PERMISSION_GRANTED) {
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
        permissionDialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de Ubicación Requerido")
                .setMessage("LocAwake necesita el permiso de ubicación para funcionar y poder avisarte cuando llegues a tu destino.\n\nPor favor, otorga el permiso de ubicación en la pantalla de Ajustes.")
                .setCancelable(false)
                .setPositiveButton("Configurar", (dialog, which) -> {
                    isReturningFromSettings = true;
                    android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    android.net.Uri uri = android.net.Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNegativeButton("Salir", (dialog, which) -> finish())
                .show();
    }

    private void showPermissionExplanationDialog() {
        if (permissionDialog != null && permissionDialog.isShowing()) {
            return;
        }
        permissionDialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Permiso de Ubicación Siempre Activo")
                .setMessage("LocAwake necesita acceder a tu ubicación 'Todo el tiempo' para que la alarma suene aunque tengas el móvil bloqueado o la app cerrada.\n\nEn la siguiente pantalla, selecciona 'Permitir todo el tiempo'.")
                .setCancelable(false)
                .setPositiveButton("Configurar", (dialog, which) -> {
                    isReturningFromSettings = true;
                    android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    android.net.Uri uri = android.net.Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNegativeButton("Salir", (dialog, which) -> finish())
                .show();
    }
}
