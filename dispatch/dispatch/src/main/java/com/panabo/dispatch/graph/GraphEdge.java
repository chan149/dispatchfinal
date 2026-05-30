package com.panabo.dispatch.graph;

/**
 * A directed road segment (edge) between two GraphNodes.
 * Weight = travel time in minutes (derived from distance + speed limit).
 */
public class GraphEdge {

    private final GraphNode from;
    private final GraphNode to;
    private final double distanceKm;     // Physical road distance in km
    private final double speedLimitKph;  // Road speed limit in km/h
    private final String roadName;
    private final RoadType roadType;

    public enum RoadType {
        HIGHWAY,        // National highway (Davao-Agusan) — faster
        ARTERIAL,       // Main city roads
        COLLECTOR,      // Secondary roads
        LOCAL           // Barangay/local roads — slower
    }

    public GraphEdge(GraphNode from, GraphNode to, double distanceKm,
                     double speedLimitKph, String roadName, RoadType roadType) {
        this.from          = from;
        this.to            = to;
        this.distanceKm    = distanceKm;
        this.speedLimitKph = speedLimitKph;
        this.roadName      = roadName;
        this.roadType      = roadType;
    }

    /**
     * Dijkstra weight = travel time in minutes.
     * Formula: (distance / speed) * 60
     * Highway gets a 15% bonus multiplier for emergency vehicles.
     */
    public double getWeightMinutes() {
        double base = (distanceKm / speedLimitKph) * 60.0;
        // Emergency vehicles move ~15% faster on highways
        if (roadType == RoadType.HIGHWAY) {
            base *= 0.85;
        }
        return base;
    }

    // ── Getters ──────────────────────────────────────────────────
    public GraphNode getFrom()           { return from; }
    public GraphNode getTo()             { return to; }
    public double    getDistanceKm()     { return distanceKm; }
    public double    getSpeedLimitKph()  { return speedLimitKph; }
    public String    getRoadName()       { return roadName; }
    public RoadType  getRoadType()       { return roadType; }

    @Override
    public String toString() {
        return String.format("Edge{%s → %s, %.2f km, %.1f min}",
                from.getId(), to.getId(), distanceKm, getWeightMinutes());
    }
}