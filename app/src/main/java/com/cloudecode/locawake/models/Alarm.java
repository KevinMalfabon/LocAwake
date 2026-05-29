package com.cloudecode.locawake.models;

public class Alarm {
    private int id;
    private String name;
    private double latitude;
    private double longitude;
    private int radius;
    private boolean isActive;
    private String creationDate;

    // Constructor para nuevas alarmas (sin ID)
    public Alarm(String name, double latitude, double longitude, int radius) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
        this.isActive = true;
        this.creationDate = dateFormatter(System.currentTimeMillis());
    }

    // Constructor para alarmas existentes (con ID)
    public Alarm(int id, String name, double latitude, double longitude, int radius, boolean isActive, String creationDate) {
        this.id = id;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.radius = radius;
        this.isActive = isActive;
        this.creationDate = creationDate;
    }

    // Getters y Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public int getRadius() { return radius; }
    public String getCreationDate() {
        return creationDate;
    }

    public boolean isActive() { return isActive; }

    public void setActive(boolean active) { isActive = active; }



    private String dateFormatter(long milliseconds) {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date(milliseconds));
    }
}