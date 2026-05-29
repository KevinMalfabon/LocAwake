package com.cloudecode.locawake;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HelpActivity extends AppCompatActivity {

    private TextInputEditText etDescription;
    private TextView txtAttachedFiles;
    private Button btnSend;
    private ProgressBar progressSend;
    private ArrayList<Uri> attachedUris = new ArrayList<>();

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private FirebaseStorage storage = FirebaseStorage.getInstance();

    private final ActivityResultLauncher<String> mGetMultipleContent = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            uris -> {
                if (uris != null && !uris.isEmpty()) {
                    attachedUris.clear();
                    attachedUris.addAll(uris);
                    txtAttachedFiles.setVisibility(View.VISIBLE);
                    txtAttachedFiles.setText(uris.size() + " archivo(s) adjunto(s).");
                }
            }
    );

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();
            if (v instanceof android.widget.EditText) {
                android.graphics.Rect outRect = new android.graphics.Rect();
                v.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) ev.getRawX(), (int) ev.getRawY())) {
                    v.clearFocus();
                    android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help);

        // 1. Configuración de la Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Inicialización de vistas
        etDescription = findViewById(R.id.et_help_description);
        txtAttachedFiles = findViewById(R.id.txt_attached_files);
        btnSend = findViewById(R.id.btn_send_report);
        progressSend = findViewById(R.id.progress_send);

        // 3. Listeners de botones
        findViewById(R.id.btn_attach_images).setOnClickListener(v -> {
            mGetMultipleContent.launch("image/*");
        });

        btnSend.setOnClickListener(v -> uploadReport());
    }


    private void uploadReport() {
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        if (description.isEmpty() && attachedUris.isEmpty()) {
            Toast.makeText(this, "Añade una descripción o imagen.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSend.setEnabled(false);
        btnSend.setText(getString(R.string.help_sending));
        progressSend.setVisibility(View.VISIBLE);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String uid = user != null ? user.getUid() : "anonymous";
        String email = user != null ? user.getEmail() : "No_email";

        Toast.makeText(this, "Guardando reporte...", Toast.LENGTH_SHORT).show();
        Log.d("HelpActivity", "uploadReport() iniciado. Adjuntos: " + attachedUris.size());

        ArrayList<String> uploadedUrls = new ArrayList<>();

        if (attachedUris.isEmpty()) {
            saveToFirestore(uid, email, description, uploadedUrls);
        } else {
            Toast.makeText(this, "Subiendo imágenes...", Toast.LENGTH_SHORT).show();
            uploadNextImage(0, uid, email, description, uploadedUrls);
        }
    }

    private void uploadNextImage(int index, String uid, String email, String description, ArrayList<String> uploadedUrls) {
        if (index >= attachedUris.size()) {
            Log.d("HelpActivity", "Imágenes subidas: " + uploadedUrls.size() + ". Guardando en Firestore...");
            saveToFirestore(uid, email, description, uploadedUrls);
            return;
        }

        Uri uri = attachedUris.get(index);
        StorageReference ref = storage.getReference()
                .child("support_attachments/" + uid + "/" + UUID.randomUUID() + ".jpg");

        Log.d("HelpActivity", "Subiendo imagen " + (index + 1) + "/" + attachedUris.size());

        ref.putFile(uri)
                .addOnSuccessListener(snapshot -> ref.getDownloadUrl()
                        .addOnSuccessListener(downloadUri -> {
                            uploadedUrls.add(downloadUri.toString());
                            Log.d("HelpActivity", "Imagen " + (index + 1) + " subida OK.");
                            uploadNextImage(index + 1, uid, email, description, uploadedUrls);
                        })
                        .addOnFailureListener(e -> {
                            Log.e("HelpActivity", "Error obteniendo URL de imagen: " + e.getMessage(), e);
                            // Continúa aunque falle esta imagen
                            uploadNextImage(index + 1, uid, email, description, uploadedUrls);
                        }))
                .addOnFailureListener(e -> {
                    Log.e("HelpActivity", "Error subiendo imagen " + (index + 1) + ": " + e.getMessage(), e);
                    // Continúa aunque falle esta imagen
                    uploadNextImage(index + 1, uid, email, description, uploadedUrls);
                });
    }

    private void saveToFirestore(String uid, String email, String description, ArrayList<String> uploadedUrls) {
        Log.d("HelpActivity", "Guardando ticket en Firestore...");

        Map<String, Object> ticket = new HashMap<>();
        ticket.put("uid", uid);
        ticket.put("user_email", email);
        ticket.put("description", description);
        ticket.put("attachments", uploadedUrls);
        ticket.put("timestamp", System.currentTimeMillis());
        ticket.put("status", "open");

        db.collection("support_tickets").add(ticket)
                .addOnSuccessListener(docRef -> {
                    Log.d("HelpActivity", "Ticket guardado en Firestore. ID: " + docRef.getId());
                    Toast.makeText(HelpActivity.this, "Ticket guardado. Enviando email...", Toast.LENGTH_SHORT).show();
                    String supportEmail = getString(R.string.support_email);
                    sendViaAppsScript(email, description, uploadedUrls, supportEmail);
                })
                .addOnFailureListener(e -> {
                    Log.e("HelpActivity", "Error guardando en Firestore: " + e.getMessage(), e);
                    progressSend.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                    btnSend.setText(getString(R.string.help_send));
                    Toast.makeText(HelpActivity.this,
                            "Error al guardar reporte: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void sendViaAppsScript(String userEmail, String description, ArrayList<String> uploadedUrls, String targetEmail) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            Log.d("HelpActivity", "Enviando via Apps Script...");
            try {
                String scriptUrl = "https://script.google.com/macros/s/AKfycbyyybWBuDkyPn6mN44pTuRC95ovMtpH17cSVSibk-ptDbTUT0fh1Oh1APW-oqwJ3GT-LQ/exec";

                // Construir el JSON a enviar
                org.json.JSONObject json = new org.json.JSONObject();
                json.put("email", userEmail);
                json.put("description", description);
                if (!uploadedUrls.isEmpty()) {
                    org.json.JSONArray arr = new org.json.JSONArray();
                    for (String url : uploadedUrls) arr.put(url);
                    json.put("attachments", arr);
                }

                // Hacer la petición HTTP POST
                java.net.URL url = new java.net.URL(scriptUrl);
                javax.net.ssl.HttpsURLConnection conn = (javax.net.ssl.HttpsURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                byte[] body = json.toString().getBytes("UTF-8");
                conn.getOutputStream().write(body);

                int responseCode = conn.getResponseCode();
                Log.d("HelpActivity", "Apps Script response: " + responseCode);

                if (responseCode == 200 || responseCode == 302) {
                    runOnUiThread(() -> {
                        progressSend.setVisibility(View.GONE);
                        btnSend.setEnabled(true);
                        btnSend.setText(getString(R.string.help_send));
                        Toast.makeText(HelpActivity.this, getString(R.string.help_success), Toast.LENGTH_LONG).show();
                        finish();
                    });
                } else {
                    throw new Exception("Código de respuesta inesperado: " + responseCode);
                }

            } catch (Throwable e) {
                Log.e("HelpActivity", "Error en Apps Script: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    progressSend.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                    btnSend.setText(getString(R.string.help_send));
                    Toast.makeText(HelpActivity.this,
                            "Error al enviar: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            } finally {
                executor.shutdown();
            }
        });
    }
}
