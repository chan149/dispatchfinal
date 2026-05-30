package com.panabo.dispatch.graph;

import java.util.Objects;

/**
 * Represents a road intersection or waypoint on the Panabo City road network.
 * Used as vertices in the Dijkstra graph.
 */
public class GraphNode {

    private final String id;
    private final String name;
    private final double latitude;
    private final double longitude;
    private final String roadName;   // e.g. "Davao-Agusan Highway", "Quezon St"
    private final NodeType type;

    public enum NodeType {
        INTERSECTION,   // Road crossings
        STATION,        // Emergency stations
        INCIDENT,       // Dynamic incident location
        WAYPOINT        // Intermediate road point
    }

    public GraphNode(String id, String name, double latitude, double longitude,
                     String roadName, NodeType type) {
        this.id        = id;
        this.name      = name;
        this.latitude  = latitude;
        this.longitude = longitude;
        this.roadName  = roadName;
        this.type      = type;
    }

    // ── Getters ──────────────────────────────────────────────────
    public String   getId()        { return id; }
    public String   getName()      { return name; }
    public double   getLatitude()  { return latitude; }
    public double   getLongitude() { return longitude; }
    public String   getRoadName()  { return roadName; }
    public NodeType getType()      { return type; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GraphNode)) return false;
        return Objects.equals(id, ((GraphNode) o).id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return String.format("GraphNode{id='%s', name='%s', lat=%.4f, lng=%.4f}",
                id, name, latitude, longitude);
    }
}