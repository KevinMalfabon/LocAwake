package com.cloudecode.locawake.ui.home;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.cloudecode.locawake.LoginActivity;
import com.cloudecode.locawake.R;
import com.cloudecode.locawake.models.DatabaseHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class EditProfileSheet extends BottomSheetDialogFragment {

    private TextInputEditText editFirstName, editLastName;
    private Button btnSaveChanges, btnChangePhoto;
    private TextView btnDeleteAccount;
    
    private FirebaseAuth mAuth;
    private FirebaseUser user;
    
    private ActivityResultLauncher<Intent> pickImageLauncher;
    private Uri selectedImageUri = null;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        Toast.makeText(getContext(), getString(R.string.toast_photo_selected), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_edit_profile, container, false);

        editFirstName = view.findViewById(R.id.edit_first_name);
        editLastName = view.findViewById(R.id.edit_last_name);
        btnSaveChanges = view.findViewById(R.id.btn_save_changes);
        btnChangePhoto = view.findViewById(R.id.btn_change_photo);
        btnDeleteAccount = view.findViewById(R.id.btn_delete_account_in_sheet);

        mAuth = FirebaseAuth.getInstance();
        user = mAuth.getCurrentUser();

        if (user != null) {
            String displayName = user.getDisplayName();
            if (displayName != null && displayName.contains("||")) {
                String[] parts = displayName.split("\\|\\|", 2);
                editFirstName.setText(parts[0]);
                editLastName.setText(parts[1]);
            } else if (displayName != null) {
                editFirstName.setText(displayName);
            }
        }

        btnChangePhoto.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            pickImageLauncher.launch(intent);
        });

        btnSaveChanges.setOnClickListener(v -> saveProfile());
        
        btnDeleteAccount.setOnClickListener(v -> showDeleteWarning());

        return view;
    }

    private void saveProfile() {
        if (user == null) return;
        
        btnSaveChanges.setEnabled(false);
        String firstName = editFirstName.getText() != null ? editFirstName.getText().toString().trim() : "";
        String lastName = editLastName.getText() != null ? editLastName.getText().toString().trim() : "";
        String displayName = firstName + "||" + lastName;

        UserProfileChangeRequest.Builder updates = new UserProfileChangeRequest.Builder()
                .setDisplayName(displayName);

        if (selectedImageUri != null) {
            Uri internalUri = copyImageToInternalStorage(selectedImageUri);
            if (internalUri != null) {
                updates.setPhotoUri(internalUri);
            }
        }

        user.updateProfile(updates.build()).addOnCompleteListener(task -> {
            if (task.isSuccessful() && getContext() != null) {
                Toast.makeText(getContext(), R.string.profile_updated, Toast.LENGTH_SHORT).show();
                androidx.localbroadcastmanager.content.LocalBroadcastManager
                        .getInstance(getContext())
                        .sendBroadcast(new android.content.Intent("com.cloudecode.locawake.UPDATE_PROFILE"));
                dismiss();
            } else {
                btnSaveChanges.setEnabled(true);
            }
        });
    }

    private Uri copyImageToInternalStorage(Uri uri) {
        try {
            InputStream in = requireContext().getContentResolver().openInputStream(uri);
            if (in == null) return null;
            File file = new File(requireContext().getFilesDir(), "profile_pic.jpg");
            OutputStream out = new FileOutputStream(file);
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.close();
            in.close();
            return Uri.fromFile(file);
        } catch (Exception e) {
            return null;
        }
    }

    private void showDeleteWarning() {
        Context context = requireContext();

        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_delete_outline);
        if (icon != null) {
            icon.setTint(ContextCompat.getColor(context, R.color.colorPrimaryVariant));
        }

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_account_title)
                .setMessage(R.string.dialog_delete_account_message)
                .setIcon(icon)
                .setPositiveButton(R.string.action_delete_account, (d, which) -> {
                    if (user != null) {
                        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).delete();
                        user.delete().addOnCompleteListener(task -> {
                            if (task.isSuccessful() && getContext() != null) {
                                new DatabaseHelper(requireContext()).wipeLocalAlarms();
                                Intent intent = new Intent(requireContext(), LoginActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                            }
                        });
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();

        // Personalizar colores
        int titleColor = ContextCompat.getColor(context, R.color.colorTextInactive);

        TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
        if (titleView != null) {
            titleView.setTextColor(titleColor);
        }

        TextView messageView = dialog.findViewById(android.R.id.message);
        if (messageView != null) {
            messageView.setTextColor(titleColor);
            messageView.setAlpha(0.8f);
        }

        Button posBtn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
        if (posBtn != null) {
            posBtn.setTextColor(ContextCompat.getColor(context, R.color.colorPrimaryVariant));
        }
    }
}
