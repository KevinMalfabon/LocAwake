package com.cloudecode.locawake.ui.sheets;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.cloudecode.locawake.R;
import com.cloudecode.locawake.models.DatabaseHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.cloudecode.locawake.models.Alarm;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ConfigAlarmSheet extends DialogFragment {

    private int alarmId = -1; // -1 significa que es una alarma nueva

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(metrics);
            getDialog().getWindow().setLayout((int) (metrics.widthPixels * 0.90), android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.layout_config_alarm, container, false);

        // Recuperar datos del Bundle
        Bundle args = getArguments();
        double lat = args != null ? args.getDouble("lat") : 0;
        double lng = args != null ? args.getDouble("lng") : 0;

        // Si el Bundle trae un ID, estamos editando
        if (args != null && args.containsKey("id")) {
            alarmId = args.getInt("id");
        }

        EditText etName = v.findViewById(R.id.et_nombre_alarma);
        EditText etRadio = v.findViewById(R.id.et_radio_alarma);
        Button btnGuardar = v.findViewById(R.id.btn_guardar_alarma);
        SwitchMaterial switchStatus = v.findViewById(R.id.switch_alarm_status);

        int currentNightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        if (currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            int colorThumbConfig = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.colorThumbConfig);
            int cardInactiveBorder = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.cardInactiveBorder);
            int colorSecondary = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.colorSecondary);

            int[][] states = new int[][] {
                    new int[] { android.R.attr.state_checked },   // activo
                    new int[] { -android.R.attr.state_checked }   // inactivo
            };

            // activo: thumb=colorSurface, track=cardInactiveBorder
            // inactivo: thumb=colorSurface, track=colorSecondary
            // activo: thumb = colorSurface, track = cardInactiveBorder
            // inactivo: thumb = colorSurface, track = colorSecondary
            int[] thumbColors = new int[] { colorThumbConfig, colorThumbConfig };
            int[] trackColors = new int[] { colorSecondary, cardInactiveBorder };

            switchStatus.setThumbTintList(new android.content.res.ColorStateList(states, thumbColors));
            switchStatus.setTrackTintList(new android.content.res.ColorStateList(states, trackColors));
        }

        // Si estamos editando, rellenamos los campos con los valores actuales
        if (alarmId != -1) {
            etName.setText(args.getString("name"));
            etRadio.setText(String.valueOf(args.getInt("radius")));
            switchStatus.setChecked(args.getBoolean("isActive", false));
            btnGuardar.setText("Actualizar Alarma");
        } else {
            switchStatus.setChecked(true); // Nuevas alarmas por defecto: On
        }

        btnGuardar.setOnClickListener(view -> {
            String name = etName.getText().toString();
            String radioStr = etRadio.getText().toString();

            if (radioStr.isEmpty()) {
                etRadio.setError("Ingresa un radio");
                return;
            }

            int radio = Integer.parseInt(radioStr);
            boolean isChecked = switchStatus.isChecked();
            DatabaseHelper db = new DatabaseHelper(getContext());

            if (alarmId == -1) {
                // MODO CREAR
                Alarm nueva = new Alarm(name, lat, lng, radio);
                nueva.setActive(isChecked);
                db.addAlarm(nueva);
                if (isChecked && getContext() != null) {
                    verificarYDispararSiDentro(nueva);
                }

            } else {
                // MODO EDITAR
                Alarm alarmEditada = new Alarm(name, lat, lng, radio);
                alarmEditada.setId(alarmId);
                alarmEditada.setActive(isChecked);
                db.updateAlarm(alarmEditada);

                if (getContext() != null) {
                    if (isChecked) {
                        verificarYDispararSiDentro(alarmEditada);
                    } else {
                        com.cloudecode.locawake.GeofenceBroadcastReceiver.detenerAlarma(getContext());
                    }
                }
            }

            androidx.localbroadcastmanager.content.LocalBroadcastManager
                    .getInstance(requireContext())
                    .sendBroadcast(new android.content.Intent("com.cloudecode.locawake.UPDATE_ALARMS"));

            dismiss();
        });

        return v;
    }

    private void verificarYDispararSiDentro(com.cloudecode.locawake.models.Alarm alarm) {
        android.content.Context ctx = getContext();
        if (ctx == null) return;
        if (androidx.core.app.ActivityCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_FINE_LOCATION)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return;

        com.google.android.gms.location.FusedLocationProviderClient client =
                com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(ctx);
        client.getLastLocation().addOnSuccessListener(location -> {
            if (location == null) return;
            double dist = distancia(location.getLatitude(), location.getLongitude(),
                    alarm.getLatitude(), alarm.getLongitude());
            if (dist <= alarm.getRadius()) {
                com.cloudecode.locawake.GeofenceBroadcastReceiver.triggerAlarm(ctx, alarm.getName(), alarm.getId());
            }
        });
    }

    private double distancia(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}