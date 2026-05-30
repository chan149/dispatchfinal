package com.panabo.dispatch.model;

public class RouteRequest {
    private double stationLat;
    private double stationLng;
    private double incidentLat;
    private double incidentLng;
    private Long stationId;
    private Long incidentId;

    public RouteRequest() {}

    public double getStationLat() { return stationLat; }
    public void setStationLat(double stationLat) { this.stationLat = stationLat; }
    public double getStationLng() { return stationLng; }
    public void setStationLng(double stationLng) { this.stationLng = stationLng; }
    public double getIncidentLat() { return incidentLat; }
    public void setIncidentLat(double incidentLat) { this.incidentLat = incidentLat; }
    public double getIncidentLng() { return incidentLng; }
    public void setIncidentLng(double incidentLng) { this.incidentLng = incidentLng; }
    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }
    public Long getIncidentId() { return incidentId; }
    public void setIncidentId(Long incidentId) { this.incidentId = incidentId; }
}