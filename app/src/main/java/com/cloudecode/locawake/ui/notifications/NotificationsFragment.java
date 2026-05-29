package com.cloudecode.locawake.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.cloudecode.locawake.databinding.FragmentNotificationsBinding;
import com.cloudecode.locawake.models.Alarm;
import com.cloudecode.locawake.models.DatabaseHelper;

import java.util.List;

import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

public class NotificationsFragment extends Fragment {

    private FragmentNotificationsBinding binding;
    private AlarmAdapter adapter;
    private DatabaseHelper db;

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);

        db = new DatabaseHelper(getContext());

        adapter = new AlarmAdapter(new java.util.ArrayList<>());
        binding.rvAlarms.setAdapter(adapter);

        adapter.setOnOrderChangedListener(alarms -> 
            java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> db.updateAlarmOrder(alarms))
        );

        loadAlarmsAsync();

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN,
                0
        ) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                 @NonNull RecyclerView.ViewHolder viewHolder,
                                 @NonNull RecyclerView.ViewHolder target) {
                int from = viewHolder.getAdapterPosition();
                int to = target.getAdapterPosition();
                if (from != RecyclerView.NO_POSITION && to != RecyclerView.NO_POSITION) {
                    adapter.moveItem(from, to);
                    return true;
                }
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                // No swipe
            }
        });
        itemTouchHelper.attachToRecyclerView(binding.rvAlarms);

        return binding.getRoot();
    }

    private void loadAlarmsAsync() {
        if (db == null) return;
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            List<Alarm> lista = db.getAllAlarms();
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (adapter != null) {
                        adapter.refreshAlarms(lista);
                    }
                });
            }
        });
    }

    private final android.content.BroadcastReceiver updateReceiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, android.content.Intent intent) {
            loadAlarmsAsync();
        }
    };

    @Override
    public void onResume() {
        super.onResume();
        androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(requireContext())
                .registerReceiver(updateReceiver, new android.content.IntentFilter("com.cloudecode.locawake.UPDATE_ALARMS"));
        loadAlarmsAsync();
    }

    @Override
    public void onPause() {
        super.onPause();
        androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(requireContext())
                .unregisterReceiver(updateReceiver);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}