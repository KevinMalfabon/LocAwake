package com.cloudecode.locawake.models;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "LocAwake.db";
    private static final int DATABASE_VERSION = 2;

    // Nombre de tabla y columnas
    private static final String TABLE_ALARMS = "alarms";
    private static final String COL_ID = "id";
    private static final String COL_NAME = "name";
    private static final String COL_LAT = "latitude";
    private static final String COL_LNG = "longitude";
    private static final String COL_RADIUS = "radius";
    private static final String COL_ACTIVE = "is_active";
    private static final String COL_DATE = "creation_date";
    private static final String COL_SORT_ORDER = "sort_order";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_ALARMS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NAME + " TEXT, " +
                COL_LAT + " REAL, " +
                COL_LNG + " REAL, " +
                COL_RADIUS + " INTEGER, " +
                COL_ACTIVE + " INTEGER, " +
                COL_DATE + " TEXT, " +
                COL_SORT_ORDER + " INTEGER DEFAULT 0)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COL_SORT_ORDER + " INTEGER DEFAULT 0");
            Cursor c = db.rawQuery("SELECT " + COL_ID + " FROM " + TABLE_ALARMS + " ORDER BY " + COL_ID + " DESC", null);
            int i = 0;
            while (c.moveToNext()) {
                int id = c.getInt(0);
                db.execSQL("UPDATE " + TABLE_ALARMS + " SET " + COL_SORT_ORDER + " = ? WHERE " + COL_ID + " = ?",
                        new Object[]{i++, id});
            }
            c.close();
        }
    }

    // INSERTAR ALARMA
    public void addAlarm(Alarm alarm) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, alarm.getName());
        values.put(COL_LAT, alarm.getLatitude());
        values.put(COL_LNG, alarm.getLongitude());
        values.put(COL_RADIUS, alarm.getRadius());
        values.put(COL_ACTIVE, alarm.isActive() ? 1 : 0);
        values.put(COL_DATE, alarm.getCreationDate());
        // Nuevas alarmas al inicio
        values.put(COL_SORT_ORDER, -System.currentTimeMillis()); 
        long newId = db.insert(TABLE_ALARMS, null, values);
        db.close();

        if (newId != -1) {
            alarm.setId((int) newId);
            pushToFirestore(alarm);
        }
    }

    // LEER TODAS LAS ALARMAS
    public List<Alarm> getAllAlarms() {
        List<Alarm> alarmList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_ALARMS + " ORDER BY " + COL_SORT_ORDER + ", " + COL_ID + " DESC", null);

        if (cursor.moveToFirst()) {
            do {
                Alarm alarm = new Alarm(
                        cursor.getInt(0),
                        cursor.getString(1),
                        cursor.getDouble(2),
                        cursor.getDouble(3),
                        cursor.getInt(4),
                        cursor.getInt(5) == 1,
                        cursor.getString(6)
                );
                alarmList.add(alarm);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return alarmList;
    }

    public Alarm getAlarmById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_ALARMS + " WHERE " + COL_ID + " = ?",
                new String[]{String.valueOf(id)});
        Alarm alarm = null;
        if (cursor.moveToFirst()) {
            alarm = new Alarm(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getDouble(2),
                    cursor.getDouble(3),
                    cursor.getInt(4),
                    cursor.getInt(5) == 1,
                    cursor.getString(6)
            );
        }
        cursor.close();
        return alarm;
    }

    public void updateAlarmStatus(int id, boolean isActive) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_ACTIVE, isActive ? 1 : 0);

        db.update(TABLE_ALARMS, values, COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();

        // Espejo en la Nube
        Alarm alarm = getAlarmById(id);
        if (alarm != null) {
            pushToFirestore(alarm);
        }
    }

    public void updateAlarmOrder(java.util.List<Alarm> orderedAlarms) {
        SQLiteDatabase db = this.getWritableDatabase();
        for (int i = 0; i < orderedAlarms.size(); i++) {
            ContentValues values = new ContentValues();
            values.put(COL_SORT_ORDER, i);
            db.update(TABLE_ALARMS, values, COL_ID + " = ?",
                    new String[]{String.valueOf(orderedAlarms.get(i).getId())});
        }
        db.close();
    }

    public void deleteAlarm(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_ALARMS, COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();

        // Espejo en la Nube
        deleteFromFirestore(id);
    }

    public void updateAlarm(Alarm alarm) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, alarm.getName());
        values.put(COL_RADIUS, alarm.getRadius());
        values.put(COL_ACTIVE, alarm.isActive() ? 1 : 0);
        values.put(COL_DATE, alarm.getCreationDate()); // Actualizamos la fecha a la de edición

        db.update(TABLE_ALARMS, values, COL_ID + " = ?", new String[]{String.valueOf(alarm.getId())});
        db.close();

        // Espejo en la Nube
        pushToFirestore(alarm);
    }

    // --- FIREBASE SYNC (Espejo en la Nube) --- //
    private void pushToFirestore(Alarm alarm) {
        if (alarm == null) return;
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("id", alarm.getId());
            data.put("name", alarm.getName());
            data.put("latitude", alarm.getLatitude());
            data.put("longitude", alarm.getLongitude());
            data.put("radius", alarm.getRadius());
            data.put("isActive", alarm.isActive());
            data.put("creationDate", alarm.getCreationDate());

            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .collection("alarms").document(String.valueOf(alarm.getId()))
                    .set(data);
        }
    }

    private void deleteFromFirestore(int alarmId) {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .collection("alarms").document(String.valueOf(alarmId))
                    .delete();
        }
    }

    // --- FIREBASE SYNC PULL (Descarga desde la Nube) --- //
    public void wipeLocalAlarmsAndImport(java.util.List<Alarm> remoteAlarms) {
        SQLiteDatabase db = this.getWritableDatabase();
        // Borramos rastro de perfiles anteriores
        db.execSQL("DELETE FROM " + TABLE_ALARMS);
        
        for (Alarm alarm : remoteAlarms) {
            ContentValues values = new ContentValues();
            values.put(COL_ID, alarm.getId()); // Inyectamos el ID explícito de Firestore
            values.put(COL_NAME, alarm.getName());
            values.put(COL_LAT, alarm.getLatitude());
            values.put(COL_LNG, alarm.getLongitude());
            values.put(COL_RADIUS, alarm.getRadius());
            values.put(COL_ACTIVE, alarm.isActive() ? 1 : 0);
            values.put(COL_DATE, alarm.getCreationDate());
            values.put(COL_SORT_ORDER, -System.currentTimeMillis()); 
            db.insert(TABLE_ALARMS, null, values);
        }
        db.close();
    }

    public void wipeLocalAlarms() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_ALARMS);
        db.close();
    }
}