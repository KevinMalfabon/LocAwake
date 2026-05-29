package com.cloudecode.locawake.ui.map;

import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.Manifest;
import android.os.Build;


import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.cloudecode.locawake.GeofenceBroadcastReceiver;
import com.cloudecode.locawake.R;
import com.cloudecode.locawake.models.Alarm;
import com.cloudecode.locawake.databinding.FragmentMapBinding;
import com.cloudecode.locawake.ui.sheets.ConfigAlarmSheet;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapFragment extends Fragment implements com.google.android.gms.maps.OnMapReadyCallback {

    private FragmentMapBinding binding;
    private com.google.android.gms.maps.GoogleMap mMap;
    private LatLng selectedLatLng;
    private com.google.android.gms.location.FusedLocationProviderClient fusedLocationClient;
    private com.google.android.gms.location.GeofencingClient geofencingClient;
    private android.app.PendingIntent geofencePendingIntent;

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        geofencingClient = com.google.android.gms.location.LocationServices.getGeofencingClient(requireActivity());

        // 1. Configurar el botón de buscar
        binding.btnSearch.setOnClickListener(v -> {
            String texto = binding.etSearch.getText().toString();
            if (!texto.isEmpty()) {
                buscarDireccion(texto);
            }
        });

        // 2. Configurar para que busque al presionar "Enter" en el teclado
        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            String texto = binding.etSearch.getText().toString();
            if (!texto.isEmpty()) {
                buscarDireccion(texto);
            }
            return false;
        });

        // Inicializar el mapa (esto ya lo tenías)
        com.google.android.gms.maps.SupportMapFragment mapFragment = (com.google.android.gms.maps.SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Conectando el boton de enfocar barra de búsqueda
        binding.fabFocusSearch.setOnClickListener(v -> {
            binding.etSearch.requestFocus();
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) requireActivity().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(binding.etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            }
        });

        // Conectando el boton de mi ubicación
        binding.fabMyLocation.setOnClickListener(v -> {
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
                    if (location != null) {
                        LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
                    }
                });
            }
        });

        // Conectando el boton de configurar alarma
        binding.fabSetAlarm.setOnClickListener(v -> {
            if (selectedLatLng != null) {
                ConfigAlarmSheet bottomSheet = new ConfigAlarmSheet();

                // PASAR DATOS AL SHEET
                Bundle bundle = new Bundle();
                bundle.putDouble("lat", selectedLatLng.latitude);
                bundle.putDouble("lng", selectedLatLng.longitude);
                bottomSheet.setArguments(bundle);

                getChildFragmentManager().registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewDestroyed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                        super.onFragmentViewDestroyed(fm, f);
                        if (f instanceof ConfigAlarmSheet) {
                            mMap.clear();
                            drawSavedAlarms();
                            binding.fabSetAlarm.setVisibility(View.GONE); // Ocultar el botón tras guardar
                            getChildFragmentManager().unregisterFragmentLifecycleCallbacks(this);
                        }
                    }
                }, false);

                bottomSheet.show(getChildFragmentManager(), "ConfigAlarmSheet");
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onMapReady(@NonNull com.google.android.gms.maps.GoogleMap googleMap) {
        mMap = googleMap;

        mMap.setPadding(0, 0, 0, 100);

        // Comprobar y Setear tema oscuro del mapa
        int currentNightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        if (currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            try {
                boolean success = mMap.setMapStyle(
                        com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark));
            } catch (android.content.res.Resources.NotFoundException e) {
                // Ignore
            }
        }

        // Destape Elegante por Alfa: El mapa se inicia transparente (XML) para ocultar el flash nativo blanco de Google.
        // Aquí forzamos su aparición suave (Fade In) después de haberle inyectado nuestros estilos oscuros al motor renderizador.
        View rawMapView = null;
        if (getChildFragmentManager().findFragmentById(R.id.map) != null) {
            rawMapView = getChildFragmentManager().findFragmentById(R.id.map).getView();
        }
        if (rawMapView == null && binding != null && binding.getRoot() != null) {
            rawMapView = binding.getRoot().findViewById(R.id.map);
        }
        if (rawMapView != null) {
            rawMapView.animate().alpha(1f).setDuration(600).start();
        }

        // 1. Verificar permisos y pedir Notificaciones en Android 13+
        if (Build.VERSION.SDK_INT >= 33) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 101);
            }
        }

        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            // 2. Habilitar el punto azul de ubicación
            mMap.setMyLocationEnabled(true);
            mMap.getUiSettings().setMyLocationButtonEnabled(false);
            mMap.getUiSettings().setCompassEnabled(true);

            // 3. OBTENER UBICACIÓN ACTUAL Y MOVER CÁMARA AUTOMÁTICAMENTE
            fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
                if (location != null) {
                    // Crear coordenadas de la posicion actual
                    LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());

                    // Mover la cámara instantaneamente a tu posicion con un zoom de 15
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
                } else {
                    // Si la ubicación es nula (ej: GPS apagado), puedes poner una por defecto
                    LatLng defaultPos = new LatLng(40.4167, -3.7032); // Madrid por ejemplo
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultPos, 5f));

                }
            });

        } else {
            // Si no hay permisos, pedirlos
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }

        // 2. Click largo para agregar un destino
        mMap.setOnMapLongClickListener(latLng -> {
            // 1. Limpiar mapa
            mMap.clear();
            selectedLatLng = latLng;

            // 2. Marcador con clic prolongado
            mMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title("Destino seleccionado")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))); // Color Azul

            binding.fabSetAlarm.setVisibility(View.VISIBLE);
        });

        // 3. Tocar marcador existente
        mMap.setOnMarkerClickListener(marker -> {
            if (marker.getTag() instanceof Alarm) {
                Alarm alarm = (Alarm) marker.getTag();
                ConfigAlarmSheet bottomSheet = new ConfigAlarmSheet();

                Bundle bundle = new Bundle();
                bundle.putInt("id", alarm.getId());
                bundle.putString("name", alarm.getName());
                bundle.putInt("radius", alarm.getRadius());
                bundle.putDouble("lat", alarm.getLatitude());
                bundle.putDouble("lng", alarm.getLongitude());
                bundle.putBoolean("isActive", alarm.isActive());
                bottomSheet.setArguments(bundle);

                getChildFragmentManager().registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewDestroyed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                        super.onFragmentViewDestroyed(fm, f);
                        if (f instanceof ConfigAlarmSheet) {
                            mMap.clear();
                            drawSavedAlarms();
                            getChildFragmentManager().unregisterFragmentLifecycleCallbacks(this);
                        }
                    }
                }, false);
                bottomSheet.show(getChildFragmentManager(), "ConfigAlarmSheet");
                return true; 
            }
            return false;
        });

        drawSavedAlarms();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 2);
                }
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mMap != null) {
            mMap.clear(); // Limpiamos marcadores temporales de búsqueda
            drawSavedAlarms(); // Dibujamos las alarmas oficiales
        }
    }

    private void buscarDireccion(String direccion) {
        Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
        try {
            List<Address> direcciones = geocoder.getFromLocationName(direccion, 1);
            if (direcciones != null && !direcciones.isEmpty()) {
                Address ubicacion = direcciones.get(0);
                LatLng pos = new LatLng(ubicacion.getLatitude(), ubicacion.getLongitude());

                // 1. LIMPIAR EL MAPA antes de poner el nuevo (esto borra el anterior)
                mMap.clear();
                selectedLatLng = pos;


                // 2. AÑADIR MARCADOR AZUL
                mMap.addMarker(new MarkerOptions()
                        .position(pos)
                        .title(direccion)
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))); // Color Azul

                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f));
                binding.fabSetAlarm.setVisibility(View.VISIBLE);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void drawSavedAlarms() {
        if (mMap == null) return;

        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            com.cloudecode.locawake.models.DatabaseHelper db = new com.cloudecode.locawake.models.DatabaseHelper(getContext());
            List<Alarm> alarmList = db.getAllAlarms();

            if (getActivity() == null) return;

            getActivity().runOnUiThread(() -> {
                int currentNightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
                boolean isNightMode = currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
                int strokeColorActive;
                int fillColorActive;
                if (isNightMode) {
                    strokeColorActive = android.graphics.Color.argb(150, 255, 255, 255);
                    fillColorActive = android.graphics.Color.argb(70, 255, 255, 255);
                } else {
                    int colorPrimary = getContext().getColor(R.color.colorPrimary);
                    strokeColorActive = android.graphics.Color.argb(150, android.graphics.Color.red(colorPrimary), android.graphics.Color.green(colorPrimary), android.graphics.Color.blue(colorPrimary));
                    fillColorActive = android.graphics.Color.argb(70, android.graphics.Color.red(colorPrimary), android.graphics.Color.green(colorPrimary), android.graphics.Color.blue(colorPrimary));
                }

                java.util.ArrayList<com.google.android.gms.location.Geofence> geofenceList = new java.util.ArrayList<>();

                for (Alarm alarm : alarmList) {
                    LatLng position = new LatLng(alarm.getLatitude(), alarm.getLongitude());

                    float markerAlpha = alarm.isActive() ? 1.0f : 0.5f;
                    com.google.android.gms.maps.model.Marker marker = mMap.addMarker(new MarkerOptions()
                            .position(position)
                            .title(alarm.getName())
                            .snippet(getString(R.string.alarm_radius_format, alarm.getRadius()))
                            .alpha(markerAlpha)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                            
                    if (marker != null) marker.setTag(alarm);

                    if (alarm.isActive()) {
                        mMap.addCircle(new CircleOptions()
                                .center(position)
                                .radius(alarm.getRadius())
                                .strokeColor(strokeColorActive)
                                .fillColor(fillColorActive)
                                .strokeWidth(2f));

                        geofenceList.add(new com.google.android.gms.location.Geofence.Builder()
                                .setRequestId("alarm_" + alarm.getId())
                                .setCircularRegion(alarm.getLatitude(), alarm.getLongitude(), alarm.getRadius())
                                .setExpirationDuration(com.google.android.gms.location.Geofence.NEVER_EXPIRE)
                                .setTransitionTypes(com.google.android.gms.location.Geofence.GEOFENCE_TRANSITION_ENTER)
                                .build());
                    } else {
                        mMap.addCircle(new CircleOptions()
                                .center(position)
                                .radius(alarm.getRadius())
                                .strokeColor(android.graphics.Color.argb(100, 150, 150, 150))
                                .fillColor(android.graphics.Color.argb(50, 150, 150, 150))
                                .strokeWidth(2f));
                    }
                }

                if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    // Update geofences bounds
                    android.content.Intent intent = new android.content.Intent(getContext(), GeofenceBroadcastReceiver.class);
                    android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(
                            getContext(), 0, intent,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_MUTABLE);
                            
                    geofencingClient.removeGeofences(pi).addOnSuccessListener(aVoid -> {
                        if (!geofenceList.isEmpty()) {
                            registrarGeofences(geofenceList);
                        }
                    });

                    // Bypass Check: Validate immediate triggering doing just ONE Location API call for all alarms
                    fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
                        if (loc != null) {
                            for (Alarm alarm : alarmList) {
                                if (alarm.isActive()) {
                                    float[] res = new float[1];
                                    android.location.Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), alarm.getLatitude(), alarm.getLongitude(), res);
                                    if (res[0] <= alarm.getRadius()) {
                                        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
                                            com.cloudecode.locawake.models.DatabaseHelper databaseHelper = new com.cloudecode.locawake.models.DatabaseHelper(getContext());
                                            databaseHelper.updateAlarmStatus(alarm.getId(), false);
                                        });
                                        GeofenceBroadcastReceiver.triggerAlarm(getContext(), alarm.getName(), alarm.getId());
                                    }
                                }
                            }
                        }
                    });
                }
            });
        });
    }

    private void registrarGeofences(java.util.List<com.google.android.gms.location.Geofence> geofenceList) {
        com.google.android.gms.location.GeofencingRequest request = new com.google.android.gms.location.GeofencingRequest.Builder()
                .setInitialTrigger(com.google.android.gms.location.GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(geofenceList)
                .build();

        android.content.Intent intent = new android.content.Intent(getContext(), GeofenceBroadcastReceiver.class);
        geofencePendingIntent = android.app.PendingIntent.getBroadcast(
                getContext(),
                0,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_MUTABLE
        );

        geofencingClient.addGeofences(request, geofencePendingIntent)
                .addOnSuccessListener(aVoid -> {})
                .addOnFailureListener(e -> {
                    if (getContext() != null) {

                    }
                });
    }

    private void saveAlarmLocation(double lat, double lng) {
        // Lógica para guardar en base de datos o SharedPreferences

    }
}