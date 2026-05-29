package com.cloudecode.locawake;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;


import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.cloudecode.locawake.databinding.ActivityRegisterBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        binding.btnRegister.setOnClickListener(v -> crearCuenta());
        binding.txtLoginLink.setOnClickListener(v -> {
            finish();
        });
    }

    private void crearCuenta() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();
        String passwordConfirm = binding.etPasswordConfirm.getText().toString();

        if (email.isEmpty()) {
            binding.tilEmail.setError("Ingresa tu correo");
            return;
        }
        binding.tilEmail.setError(null);

        if (password.isEmpty()) {
            binding.tilPassword.setError("Ingresa una contraseña");
            return;
        }
        binding.tilPassword.setError(null);

        if (password.length() < 6) {
            binding.tilPassword.setError("La contraseña debe tener al menos 6 caracteres");
            return;
        }

        if (!password.equals(passwordConfirm)) {
            binding.tilPasswordConfirm.setError(getString(R.string.password_mismatch));
            return;
        }
        binding.tilPasswordConfirm.setError(null);

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        setLocationBasedLanguageFallback(mAuth.getCurrentUser());
                        com.cloudecode.locawake.models.DatabaseHelper db = new com.cloudecode.locawake.models.DatabaseHelper(this);
                        db.wipeLocalAlarms();
                        irAMain();
                    } else {
                        String msg = task.getException() != null
                                ? task.getException().getMessage()
                                : getString(R.string.register_error);

                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!loading);
    }

    private void irAMain() {
        startActivity(new Intent(this, MainActivity.class));
        finishAffinity();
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
}
