package com.cloudecode.locawake.ui.home;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.cloudecode.locawake.LoginActivity;
import com.cloudecode.locawake.R;
import com.cloudecode.locawake.databinding.FragmentHomeBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private FirebaseAuth mAuth;
    private ActivityResultLauncher<Intent> pickImageLauncher;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        if (selectedImageUri != null) {
                            binding.imgProfile.setImageURI(selectedImageUri);
                            uploadProfilePicture(selectedImageUri); // Auto-save picture
                        }
                    }
                });

        if (currentUser != null) {
            String email = currentUser.getEmail();
            binding.textEmail.setText((email != null && !email.isEmpty()) ? email : "Usuario invitado");
            
            String displayName = currentUser.getDisplayName();
            if (displayName != null && !displayName.isEmpty()) {
                if (displayName.contains("||")) {
                    String[] parts = displayName.split("\\|\\|", 2);
                    if (binding.textFirstName != null && binding.textLastName != null) {
                        binding.textFirstName.setText(parts[0]);
                        binding.textLastName.setText(parts[1]);
                    }
                } else {
                    if (binding.textFirstName != null && binding.textLastName != null) {
                        binding.textFirstName.setText(displayName);
                        binding.textLastName.setText("");
                    }
                }
            } else {
                if (binding.textFirstName != null && binding.textLastName != null) {
                    binding.textFirstName.setText("LocAwake");
                    binding.textLastName.setText("Usuario");
                }
            }

            if (currentUser.getPhotoUrl() != null) {
                binding.imgProfile.setImageURI(currentUser.getPhotoUrl());
            }
        }

        // Acciones
        binding.imgProfile.setOnClickListener(v -> openGallery());
        
        binding.btnEditProfile.setOnClickListener(v -> {
            EditProfileSheet sheet = new EditProfileSheet();
            if (getActivity() != null) {
                sheet.show(getActivity().getSupportFragmentManager(), "EditProfileSheet");
            }
        });

        binding.btnSignOut.setOnClickListener(v -> showSignOutDialog());
        // btnDeleteAccount in UI removed, bound to Action Sheet now.

        return root;
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void uploadProfilePicture(Uri selectedImageUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        Uri internalUri = copyImageToInternalStorage(selectedImageUri);
        if (internalUri != null) {
            UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                    .setPhotoUri(internalUri).build();
            user.updateProfile(profileUpdates);
            Toast.makeText(requireContext(), getString(R.string.toast_photo_updated), Toast.LENGTH_SHORT).show();
        }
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
            e.printStackTrace();
            return null;
        }
    }

    private void showSignOutDialog() {
        Context context = requireContext();
        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
                .setTitle(R.string.dialog_sign_out_title)
                .setMessage(R.string.dialog_sign_out_message)
                .setPositiveButton(R.string.action_sign_out, (d, which) -> {
                    new com.cloudecode.locawake.models.DatabaseHelper(context).wipeLocalAlarms();
                    mAuth.signOut();
                    navigateToLogin();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();

        // Aplicar estilos personalizados de consistencia
        int titleColor = androidx.core.content.ContextCompat.getColor(context, R.color.colorTextInactive);
        
        android.widget.TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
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
            posBtn.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.confirmationColor));
        }
    }

    private void navigateToLogin() {
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}