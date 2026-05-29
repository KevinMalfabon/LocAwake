package com.cloudecode.locawake;

import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cloudecode.locawake.models.DatabaseHelper;

public class AlarmActivity extends AppCompatActivity {

    public static final String EXTRA_ALARM_NAME = "alarm_name";
    public static final String EXTRA_ALARM_ID = "alarm_id";

    private int alarmId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        setContentView(R.layout.activity_alarm);

        alarmId = getIntent().getIntExtra(EXTRA_ALARM_ID, -1);

        String alarmName = getIntent().getStringExtra(EXTRA_ALARM_NAME);
        TextView txtMessage = findViewById(R.id.txt_alarm_message);
        if (alarmName != null && !alarmName.isEmpty()) {
            txtMessage.setText(getString(R.string.alarm_arrived_message, alarmName));
        } else {
            txtMessage.setText(R.string.alarm_arrived_generic);
        }

        android.view.View btnDismiss = findViewById(R.id.btn_dismiss_alarm);
        btnDismiss.setOnClickListener(v -> {
            if (alarmId >= 0) {
                DatabaseHelper db = new DatabaseHelper(this);
                db.updateAlarmStatus(alarmId, false);
            }
            GeofenceBroadcastReceiver.detenerAlarma(this);
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        GeofenceBroadcastReceiver.detenerAlarma(this);
    }
}
