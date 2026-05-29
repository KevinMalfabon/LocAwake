package com.cloudecode.locawake.ui.notifications;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.app.AlertDialog;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.view.View;

import androidx.core.app.ActivityCompat;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Button;


import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.cloudecode.locawake.R;
import com.cloudecode.locawake.GeofenceBroadcastReceiver;
import com.cloudecode.locawake.models.Alarm;
import com.cloudecode.locawake.models.DatabaseHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.cloudecode.locawake.ui.sheets.ConfigAlarmSheet;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

public class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.AlarmViewHolder> {

    private List<Alarm> alarms;
    private OnOrderChangedListener orderChangedListener;

    public interface OnOrderChangedListener {
        void onOrderChanged(List<Alarm> alarms);
    }

    public AlarmAdapter(List<Alarm> alarms) {
        this.alarms = alarms;
    }

    public void setOnOrderChangedListener(OnOrderChangedListener listener) {
        this.orderChangedListener = listener;
    }

    public void refreshAlarms(List<Alarm> newAlarms) {
        alarms.clear();
        alarms.addAll(newAlarms);
        notifyDataSetChanged();
    }

    public void moveItem(int from, int to) {
        Alarm alarm = alarms.remove(from);
        alarms.add(to, alarm);
        notifyItemMoved(from, to);
        if (orderChangedListener != null) {
            orderChangedListener.onOrderChanged(alarms);
        }
    }

    @NonNull
    @Override
    public AlarmViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alarm, parent, false);
        return new AlarmViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlarmViewHolder holder, int position) {
        Alarm alarm = alarms.get(position);
        holder.txtName.setText(alarm.getName());
        holder.txtDetails.setText(holder.itemView.getContext().getString(R.string.alarm_radius_format, alarm.getRadius()));
        holder.txtFecha.setText(holder.itemView.getContext().getString(R.string.alarm_created_format, alarm.getCreationDate()));

        // 1. Evitar conflictos de reciclaje: quitar el listener antes de setear el estado
        holder.switchAlarm.setOnCheckedChangeListener(null);
        holder.switchAlarm.setChecked(alarm.isActive());

        // 2. Establecer el color inicial de la tarjeta
        updateCardColor(holder, alarm.isActive());

        // 3. Escuchar cuando el usuario cambia el switch
        // En AlarmAdapter.java
        holder.switchAlarm.setOnCheckedChangeListener((buttonView, isChecked) -> {
            alarm.setActive(isChecked);
            Context ctx = holder.itemView.getContext();

            DatabaseHelper db = new DatabaseHelper(ctx);
            db.updateAlarmStatus(alarm.getId(), isChecked);

            updateCardColor(holder, isChecked);

            if (isChecked) {
                // Si activan la alarma, verificar si ya están dentro del radio → sonar de inmediato
                verificarYDispararSiDentro(ctx, alarm);
            } else {
                GeofenceBroadcastReceiver.detenerAlarma(ctx);
            }

        });

        // Botón editar
        holder.btnEdit.setOnClickListener(v -> openConfigAlarmSheet(v, alarm));

        // Botón eliminar
        holder.btnDelete.setOnClickListener(v -> mostrarConfirmacionEliminar(holder, alarm));

        // Tocar la tarjeta: efecto ripple sin acción (la tarjeta ya tiene selectableItemBackground)
        holder.itemView.setClickable(true);
        holder.itemView.setOnClickListener(v -> { /* Sin acción, solo efecto visual */ });
    }

    @Override
    public int getItemCount() { return alarms.size(); }

    static class AlarmViewHolder extends RecyclerView.ViewHolder {
        TextView txtName, txtDetails, txtFecha;
        SwitchMaterial switchAlarm;
        ImageButton btnEdit;
        ImageButton btnDelete;

        public AlarmViewHolder(@NonNull View itemView) {
            super(itemView);
            txtName = itemView.findViewById(R.id.txt_alarm_name);
            txtDetails = itemView.findViewById(R.id.txt_alarm_details);
            txtFecha = itemView.findViewById(R.id.txt_fecha);
            switchAlarm = itemView.findViewById(R.id.switch_alarm);
            btnEdit = itemView.findViewById(R.id.btn_edit_alarm);
            btnDelete = itemView.findViewById(R.id.btn_delete_alarm);
        }
    }

    private void mostrarConfirmacionEliminar(AlarmViewHolder holder, Alarm alarm) {
        Context context = holder.itemView.getContext();

        Drawable icon = ContextCompat.getDrawable(context, R.drawable.ic_delete_outline);
        if (icon != null) {
            icon.setTint(ContextCompat.getColor(context, R.color.colorPrimary));
        }

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
                .setTitle(R.string.delete_alarm_title)
                .setMessage(context.getString(R.string.delete_alarm_message, alarm.getName()))
                .setIcon(icon)
                .setPositiveButton(R.string.delete, (d, which) -> eliminarAlarma(context, holder.getBindingAdapterPosition(), alarm))
                .setNegativeButton(R.string.cancel, null)
                .show();

        // Aplicar estilos personalizados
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

    private void eliminarAlarma(Context context, int position, Alarm alarm) {
        int idx = position;
        if (idx < 0 || idx >= alarms.size()) {
            for (int i = 0; i < alarms.size(); i++) {
                if (alarms.get(i).getId() == alarm.getId()) {
                    idx = i;
                    break;
                }
            }
        }
        if (idx < 0 || idx >= alarms.size()) return;

        DatabaseHelper db = new DatabaseHelper(context);
        db.deleteAlarm(alarm.getId());
        alarms.remove(idx);
        notifyItemRemoved(idx);
        if (orderChangedListener != null) {
            orderChangedListener.onOrderChanged(alarms);
        }

    }

    private void openConfigAlarmSheet(View v, Alarm alarm) {
        ConfigAlarmSheet sheet = new ConfigAlarmSheet();
        Bundle bundle = new Bundle();
        bundle.putInt("id", alarm.getId());
        bundle.putString("name", alarm.getName());
        bundle.putInt("radius", alarm.getRadius());
        bundle.putDouble("lat", alarm.getLatitude());
        bundle.putDouble("lng", alarm.getLongitude());
        bundle.putBoolean("isActive", alarm.isActive());
        sheet.setArguments(bundle);

        if (v.getContext() instanceof androidx.fragment.app.FragmentActivity) {
            androidx.fragment.app.FragmentActivity activity = (androidx.fragment.app.FragmentActivity) v.getContext();
            sheet.show(activity.getSupportFragmentManager(), "ConfigAlarmSheet");
        }
    }

    private void verificarYDispararSiDentro(Context context, Alarm alarm) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        FusedLocationProviderClient locationClient = LocationServices.getFusedLocationProviderClient(context);
        locationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location == null) return;
            double distancia = distanciaEnMetros(
                    location.getLatitude(), location.getLongitude(),
                    alarm.getLatitude(), alarm.getLongitude()
            );
            if (distancia <= alarm.getRadius()) {
                GeofenceBroadcastReceiver.triggerAlarm(context, alarm.getName(), alarm.getId());
            }
        });
    }

    private double distanciaEnMetros(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371000; // Radio de la Tierra en metros
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private void updateCardColor(AlarmViewHolder holder, boolean isActive) {
        Context ctx = holder.itemView.getContext();

        int titleColor;
        int detailColor;
        int dateColor;
        
        int iconColor = isActive ? ctx.getColor(R.color.cardActiveBorder) : ctx.getColor(R.color.cardInactiveBorder);
        int switchColor = isActive ? ctx.getColor(R.color.colorActiveSwitch) : ctx.getColor(R.color.colorInactiveSwitch);
        int actionIconColor = isActive ? ctx.getColor(R.color.colorTextActiveDate) : ctx.getColor(R.color.colorInactiveEditDelete);

        if (holder.itemView instanceof com.google.android.material.card.MaterialCardView) {
            com.google.android.material.card.MaterialCardView card = (com.google.android.material.card.MaterialCardView) holder.itemView;
            if (isActive) {
                card.setCardBackgroundColor(ctx.getColor(R.color.cardActiveBackground));
                card.setStrokeColor(iconColor);
                card.setStrokeWidth((int) (2 * ctx.getResources().getDisplayMetrics().density));
            } else {
                card.setCardBackgroundColor(ctx.getColor(R.color.cardInactiveBackground));
                card.setStrokeColor(iconColor);
                card.setStrokeWidth((int) (2 * ctx.getResources().getDisplayMetrics().density));
            }
        }


        if (isActive) {
            titleColor = ctx.getColor(R.color.colorTextActive);
            detailColor = ctx.getColor(R.color.colorTextActiveVariant);
            dateColor = ctx.getColor(R.color.colorTextActiveDate);
        } else {
            titleColor = ctx.getColor(R.color.colorTextInactive);
            detailColor = ctx.getColor(R.color.colorTextInactiveVariant);
            dateColor = ctx.getColor(R.color.colorTextInactiveDate);
        }

        holder.txtName.setTextColor(titleColor);
        holder.txtDetails.setTextColor(detailColor);
        holder.txtFecha.setTextColor(dateColor);

        holder.btnEdit.setColorFilter(actionIconColor);
        holder.btnDelete.setColorFilter(actionIconColor);
        
        // Unificar color del switch
        holder.switchAlarm.setThumbTintList(null);
        holder.switchAlarm.setTrackTintList(android.content.res.ColorStateList.valueOf(switchColor));
        holder.switchAlarm.setAlpha(isActive ? 1.0f : 0.6f);
    }
}
