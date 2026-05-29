package com.cloudecode.locawake;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.RadioGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.core.os.LocaleListCompat;

import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SettingsActivity extends AppCompatActivity {

    private RadioGroup rgTheme;
    public static final String PREFS_NAME = "LocAwakePrefs";
    public static final String KEY_THEME = "app_theme";

    // Theme constants
    public static final int THEME_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int THEME_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int THEME_DARK = AppCompatDelegate.MODE_NIGHT_YES;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rgTheme = findViewById(R.id.rg_theme);

        // Load current setting from SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        int currentTheme = prefs.getInt(KEY_THEME, THEME_SYSTEM);

        if (currentTheme == THEME_LIGHT) {
            rgTheme.check(R.id.rb_theme_light);
        } else if (currentTheme == THEME_DARK) {
            rgTheme.check(R.id.rb_theme_dark);
        } else {
            rgTheme.check(R.id.rb_theme_system);
        }

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int newTheme = THEME_SYSTEM;
            if (checkedId == R.id.rb_theme_light) {
                newTheme = THEME_LIGHT;
            } else if (checkedId == R.id.rb_theme_dark) {
                newTheme = THEME_DARK;
            }

            // Save locally
            prefs.edit().putInt(KEY_THEME, newTheme).apply();
            // Apply immediately
            AppCompatDelegate.setDefaultNightMode(newTheme);

            // Sync to Firebase
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                Map<String, Object> data = new HashMap<>();
                data.put("theme_mode", newTheme);
                db.collection("users").document(user.getUid())
                        .update(data)
                        // Si no existe el documento preferences, quizás falle, pero como usamos el doc del usuario principal de alarms:
                        // DatabaseHelper usa db.collection("users").document(user.getUid()).collection("alarms")
                        // Así que el documento user.getUid() puede existir o no. Usamos set() con merge.
                        .addOnFailureListener(e -> {
                            // If update fails because document doesn't exist, try set with merge options.
                            db.collection("users").document(user.getUid())
                                    .set(data, com.google.firebase.firestore.SetOptions.merge());
                        });
            }
        });

        // Language setup
        AutoCompleteTextView autoLanguage = findViewById(R.id.auto_language);
        String[] languages = {
            getString(R.string.lang_es), 
            getString(R.string.lang_en), 
            getString(R.string.lang_fr), 
            getString(R.string.lang_pt), 
            getString(R.string.lang_uk),
            getString(R.string.lang_de)
        };
        String[] languageCodes = {"es", "en", "fr", "pt", "uk", "de"};

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, R.layout.item_dropdown, languages) {
            @androidx.annotation.NonNull
            @Override
            public android.widget.Filter getFilter() {
                return new android.widget.Filter() {
                    @Override
                    protected FilterResults performFiltering(CharSequence constraint) {
                        FilterResults results = new FilterResults();
                        results.values = languages;
                        results.count = languages.length;
                        return results;
                    }

                    @Override
                    protected void publishResults(CharSequence constraint, FilterResults results) {
                        notifyDataSetChanged();
                    }
                };
            }
        };
        autoLanguage.setAdapter(adapter);

        // Load current from SharedPreferences
        String currentLang = prefs.getString("app_language", "es");
        for (int i = 0; i < languageCodes.length; i++) {
            if (languageCodes[i].equals(currentLang)) {
                autoLanguage.setText(languages[i], false);
                break;
            }
        }

        autoLanguage.setOnItemClickListener((parent, view, position, id) -> {
            String selectedLangCode = languageCodes[position];
            
            // Save locally
            prefs.edit().putString("app_language", selectedLangCode).apply();
            
            // Apply language
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedLangCode));
            // Sync to Firebase
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                Map<String, Object> data = new HashMap<>();
                data.put("language", selectedLangCode);
                db.collection("users").document(user.getUid())
                        .set(data, com.google.firebase.firestore.SetOptions.merge());
            }

            // Redirect to welcome screen (MainActivity)
            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();

            autoLanguage.clearFocus();
        });

        autoLanguage.setOnDismissListener(() -> {
            autoLanguage.clearFocus();
        });
    }
}
