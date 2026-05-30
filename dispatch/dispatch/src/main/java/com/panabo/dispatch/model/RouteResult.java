package com.panabo.dispatch.model;

import java.util.List;

public class RouteResult {
    private boolean reachable;
    private double totalDistanceKm;
    private double totalTimeMinutes;
    private String summary;
    private List<double[]> waypoints;
    private List<String> roadSegments;
    private Long selectedStationId;
    private String selectedStationName;
    private List<EdgeDetail> edgeDetails;
    private int availableUnits;   // NEW

    // Inner class for detailed edge information
    public static class EdgeDetail {
        private String roadName;
        private double distanceKm;
        private double timeMinutes;
        private double cumulativeTimeMinutes;

        public EdgeDetail() {}

        public EdgeDetail(String roadName, double distanceKm, double timeMinutes, double cumulativeTimeMinutes) {
            this.roadName = roadName;
            this.distanceKm = distanceKm;
            this.timeMinutes = timeMinutes;
            this.cumulativeTimeMinutes = cumulativeTimeMinutes;
        }

        public String getRoadName() { return roadName; }
        public void setRoadName(String roadName) { this.roadName = roadName; }
        public double getDistanceKm() { return distanceKm; }
        public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
        public double getTimeMinutes() { return timeMinutes; }
        public void setTimeMinutes(double timeMinutes) { this.timeMinutes = timeMinutes; }
        public double getCumulativeTimeMinutes() { return cumulativeTimeMinutes; }
        public void setCumulativeTimeMinutes(double cumulativeTimeMinutes) { this.cumulativeTimeMinutes = cumulativeTimeMinutes; }
    }

    public RouteResult() {}

    // Getters and setters (including new one)
    public boolean isReachable() { return reachable; }
    public void setReachable(boolean reachable) { this.reachable = reachable; }

    public double getTotalDistanceKm() { return totalDistanceKm; }
    public void setTotalDistanceKm(double totalDistanceKm) { this.totalDistanceKm = totalDistanceKm; }

    public double getTotalTimeMinutes() { return totalTimeMinutes; }
    public void setTotalTimeMinutes(double totalTimeMinutes) { this.totalTimeMinutes = totalTimeMinutes; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public List<double[]> getWaypoints() { return waypoints; }
    public void setWaypoints(List<double[]> waypoints) { this.waypoints = waypoints; }

    public List<String> getRoadSegments() { return roadSegments; }
    public void setRoadSegments(List<String> roadSegments) { this.roadSegments = roadSegments; }

    public Long getSelectedStationId() { return selectedStationId; }
    public void setSelectedStationId(Long selectedStationId) { this.selectedStationId = selectedStationId; }

    public String getSelectedStationName() { return selectedStationName; }
    public void setSelectedStationName(String selectedStationName) { this.selectedStationName = selectedStationName; }

    public List<EdgeDetail> getEdgeDetails() { return edgeDetails; }
    public void setEdgeDetails(List<EdgeDetail> edgeDetails) { this.edgeDetails = edgeDetails; }

    public int getAvailableUnits() { return availableUnits; }
    public void setAvailableUnits(int availableUnits) { this.availableUnits = availableUnits; }
}