package com.panabo.dispatch.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PanaboCityGraph {

    private static final Logger log = LoggerFactory.getLogger(PanaboCityGraph.class);

    private final Map<String, GraphNode>       nodes         = new LinkedHashMap<>();
    private final Map<String, List<GraphEdge>> adjacencyList = new HashMap<>();

    public PanaboCityGraph() {
        buildGraph();
        densifyEdges(50.0);   // add a point every 50 meters
        log.info("PanaboCityGraph initialised: {} nodes, {} edges",
                nodes.size(),
                adjacencyList.values().stream().mapToInt(List::size).sum());
    }

    // ═══════════════════════════════════════════════════════════
    //  BUILD THE GRAPH (full road network – your original working version)
    // ═══════════════════════════════════════════════════════════
    private void buildGraph() {
        // ── 1. Define all nodes (intersections / key waypoints) ──

        addNode("HWY_W1",  "Hwy – Tibungco Junction",         7.2998, 125.6703, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_W2",  "Hwy – Brgy. Kakar Crossing",      7.3010, 125.6728, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_W3",  "Hwy – San Francisco Entry",       7.3022, 125.6755, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_C1",  "Hwy – Gredu Junction",             7.3048, 125.6792, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_C2",  "Hwy – PDRRMO / Rescue",            7.3055, 125.6795, "Davao-Agusan Hwy", GraphNode.NodeType.WAYPOINT);
        addNode("HWY_C3",  "Hwy – km 47 (Accident Area)",     7.3062, 125.6810, "Davao-Agusan Hwy", GraphNode.NodeType.WAYPOINT);
        addNode("HWY_C4",  "Hwy – Panabo South Gate",         7.3074, 125.6825, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_C5",  "Hwy – Quezon St Crossing",        7.3082, 125.6842, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_C6",  "Hwy – City Hall Rotunda",         7.3090, 125.6857, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_C7",  "Hwy – Public Market North",       7.3098, 125.6868, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_E1",  "Hwy – Sto. Tomas Junction",       7.3118, 125.6892, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);
        addNode("HWY_E2",  "Hwy – Brgy. Consolacion",         7.3135, 125.6912, "Davao-Agusan Hwy", GraphNode.NodeType.INTERSECTION);

        addNode("QZ_1",    "Quezon St – South",               7.3070, 125.6838, "Quezon St", GraphNode.NodeType.INTERSECTION);
        addNode("QZ_2",    "Quezon St – BFP Fire Station",    7.3084, 125.6847, "Quezon St", GraphNode.NodeType.STATION);
        addNode("QZ_3",    "Quezon St – Public Market",       7.3095, 125.6855, "Quezon St", GraphNode.NodeType.INTERSECTION);
        addNode("QZ_4",    "Quezon St – North",               7.3105, 125.6858, "Quezon St", GraphNode.NodeType.INTERSECTION);

        addNode("JPL_1",   "J.P. Laurel – South Entry",      7.3065, 125.6820, "J.P. Laurel Ave", GraphNode.NodeType.INTERSECTION);
        addNode("JPL_2",   "J.P. Laurel – PNP Station",      7.3076, 125.6830, "J.P. Laurel Ave", GraphNode.NodeType.STATION);
        addNode("JPL_3",   "J.P. Laurel – Mid",              7.3086, 125.6835, "J.P. Laurel Ave", GraphNode.NodeType.INTERSECTION);
        addNode("JPL_4",   "J.P. Laurel – North",            7.3098, 125.6840, "J.P. Laurel Ave", GraphNode.NodeType.INTERSECTION);

        addNode("HOSP_1",  "National Hwy – Hospital Entry",  7.3100, 125.6860, "National Hwy Spur", GraphNode.NodeType.INTERSECTION);
        addNode("HOSP_2",  "Panabo Community Hospital",       7.3102, 125.6868, "National Hwy Spur", GraphNode.NodeType.STATION);

        addNode("SF_1",    "San Francisco – Main Rd",         7.3025, 125.6760, "San Francisco Rd", GraphNode.NodeType.INTERSECTION);
        addNode("SF_2",    "San Francisco – PNP Precinct",   7.3020, 125.6763, "San Francisco Rd", GraphNode.NodeType.STATION);
        addNode("SF_3",    "San Francisco – Interior",       7.3014, 125.6780, "San Francisco Rd", GraphNode.NodeType.INTERSECTION);

        addNode("ST_1",    "Sto. Tomas – Junction",          7.3120, 125.6895, "Sto. Tomas Rd", GraphNode.NodeType.INTERSECTION);
        addNode("ST_2",    "Sto. Tomas – BFP Sub-Station",  7.3140, 125.6910, "Sto. Tomas Rd", GraphNode.NodeType.STATION);
        addNode("ST_3",    "Sto. Tomas – Interior",          7.3155, 125.6920, "Sto. Tomas Rd", GraphNode.NodeType.INTERSECTION);

        addNode("GR_1",    "Gredu – Highway Entry",          7.3048, 125.6792, "Gredu Rd", GraphNode.NodeType.INTERSECTION);
        addNode("GR_2",    "Gredu – Mid",                    7.3040, 125.6780, "Gredu Rd", GraphNode.NodeType.INTERSECTION);
        addNode("GR_3",    "Gredu – Interior",               7.3030, 125.6770, "Gredu Rd", GraphNode.NodeType.INTERSECTION);

        // ── 2. Define edges (road segments) ──────────────────────

        addBiEdge("HWY_W1","HWY_W2", 0.32, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_W2","HWY_W3", 0.35, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_W3","HWY_C1", 0.45, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C1","HWY_C2", 0.08, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C2","HWY_C3", 0.18, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C3","HWY_C4", 0.20, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C4","HWY_C5", 0.22, 60, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C5","HWY_C6", 0.18, 50, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C6","HWY_C7", 0.14, 50, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_C7","HWY_E1", 0.28, 50, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);
        addBiEdge("HWY_E1","HWY_E2", 0.26, 50, "Davao-Agusan Hwy", GraphEdge.RoadType.HIGHWAY);

        addBiEdge("QZ_1",  "QZ_2",   0.18, 30, "Quezon St", GraphEdge.RoadType.ARTERIAL);
        addBiEdge("QZ_2",  "QZ_3",   0.14, 30, "Quezon St", GraphEdge.RoadType.ARTERIAL);
        addBiEdge("QZ_3",  "QZ_4",   0.12, 30, "Quezon St", GraphEdge.RoadType.ARTERIAL);

        addBiEdge("JPL_1", "JPL_2",  0.14, 30, "J.P. Laurel Ave", GraphEdge.RoadType.ARTERIAL);
        addBiEdge("JPL_2", "JPL_3",  0.12, 30, "J.P. Laurel Ave", GraphEdge.RoadType.ARTERIAL);
        addBiEdge("JPL_3", "JPL_4",  0.15, 30, "J.P. Laurel Ave", GraphEdge.RoadType.ARTERIAL);

        addBiEdge("HOSP_1","HOSP_2", 0.10, 25, "National Hwy Spur", GraphEdge.RoadType.COLLECTOR);

        addBiEdge("SF_1",  "SF_2",   0.05, 25, "San Francisco Rd", GraphEdge.RoadType.LOCAL);
        addBiEdge("SF_2",  "SF_3",   0.22, 20, "San Francisco Rd", GraphEdge.RoadType.LOCAL);

        addBiEdge("ST_1",  "ST_2",   0.28, 30, "Sto. Tomas Rd", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("ST_2",  "ST_3",   0.18, 25, "Sto. Tomas Rd", GraphEdge.RoadType.COLLECTOR);

        addBiEdge("GR_1",  "GR_2",   0.18, 25, "Gredu Rd", GraphEdge.RoadType.LOCAL);
        addBiEdge("GR_2",  "GR_3",   0.14, 20, "Gredu Rd", GraphEdge.RoadType.LOCAL);

        // ── 3. Cross-connections ────────────────────────────────
        addBiEdge("HWY_C5","QZ_1",   0.10, 30, "Quezon-Hwy Connector", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("HWY_C6","QZ_2",   0.08, 30, "Quezon-Hwy Connector", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("HWY_C7","QZ_4",   0.12, 30, "Quezon-Hwy Connector", GraphEdge.RoadType.COLLECTOR);

        addBiEdge("HWY_C4","JPL_1",  0.10, 30, "Laurel-Hwy Connector", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("HWY_C5","JPL_2",  0.14, 30, "Laurel-Hwy Connector", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("HWY_C6","JPL_4",  0.18, 30, "Laurel-Hwy Connector", GraphEdge.RoadType.COLLECTOR);

        addBiEdge("HWY_C7","HOSP_1", 0.12, 30, "Hospital Connector",   GraphEdge.RoadType.COLLECTOR);
        addBiEdge("QZ_4",  "HOSP_1", 0.10, 25, "Hospital Connector",   GraphEdge.RoadType.COLLECTOR);

        addBiEdge("HWY_W3","SF_1",   0.05, 25, "San Francisco Connector", GraphEdge.RoadType.LOCAL);
        addBiEdge("HWY_E1","ST_1",   0.06, 30, "Sto. Tomas Connector", GraphEdge.RoadType.COLLECTOR);
        addBiEdge("HWY_C1","GR_1",   0.05, 25, "Gredu Connector",      GraphEdge.RoadType.LOCAL);

        addBiEdge("QZ_1",  "JPL_1",  0.16, 25, "Cross St",             GraphEdge.RoadType.LOCAL);
        addBiEdge("QZ_2",  "JPL_3",  0.14, 25, "Cross St",             GraphEdge.RoadType.LOCAL);
        addBiEdge("JPL_4", "QZ_3",   0.12, 25, "Cross St",             GraphEdge.RoadType.LOCAL);

        addBiEdge("HWY_C2","GR_1",   0.22, 30, "Rescue Access Rd",     GraphEdge.RoadType.COLLECTOR);
    }

    // ═══════════════════════════════════════════════════════════
    //  DENSIFICATION – add intermediate points every X meters
    // ═══════════════════════════════════════════════════════════
    private void densifyEdges(double intervalMeters) {
        log.info("Densifying edges with interval {} meters...", intervalMeters);
        List<GraphEdge> allEdges = new ArrayList<>();
        adjacencyList.values().forEach(allEdges::addAll);
        int edgeCountBefore = allEdges.size();

        for (GraphEdge edge : allEdges) {
            GraphNode from = edge.getFrom();
            GraphNode to = edge.getTo();
            double distKm = edge.getDistanceKm();
            double totalMeters = distKm * 1000;
            if (totalMeters <= intervalMeters) continue;

            int numSegments = (int) Math.ceil(totalMeters / intervalMeters);
            double stepKm = distKm / numSegments;

            List<GraphNode> newNodes = new ArrayList<>();
            for (int i = 1; i < numSegments; i++) {
                double ratio = (i * stepKm) / distKm;
                double lat = from.getLatitude() + (to.getLatitude() - from.getLatitude()) * ratio;
                double lng = from.getLongitude() + (to.getLongitude() - from.getLongitude()) * ratio;
                String nodeId = from.getId() + "_to_" + to.getId() + "_interp_" + i;
                GraphNode interpNode = new GraphNode(
                    nodeId,
                    "Waypoint on " + edge.getRoadName(),
                    lat, lng,
                    edge.getRoadName(),
                    GraphNode.NodeType.WAYPOINT
                );
                addNodeIfAbsent(interpNode);
                newNodes.add(interpNode);
            }

            // Remove original edge (both directions)
            removeEdge(from.getId(), to.getId());
            removeEdge(to.getId(), from.getId());

            // Add new edges: from → interp1 → interp2 → ... → to
            GraphNode prev = from;
            for (GraphNode interp : newNodes) {
                addBiEdge(prev.getId(), interp.getId(),
                          stepKm, edge.getSpeedLimitKph(),
                          edge.getRoadName(), edge.getRoadType());
                prev = interp;
            }
            addBiEdge(prev.getId(), to.getId(),
                      stepKm, edge.getSpeedLimitKph(),
                      edge.getRoadName(), edge.getRoadType());
        }

        int newEdgeCount = adjacencyList.values().stream().mapToInt(List::size).sum();
        log.info("Densification complete: {} edges → {} edges, {} nodes",
                edgeCountBefore, newEdgeCount, nodes.size());
    }

    private void addNodeIfAbsent(GraphNode node) {
        if (!nodes.containsKey(node.getId())) {
            nodes.put(node.getId(), node);
            adjacencyList.putIfAbsent(node.getId(), new ArrayList<>());
        }
    }

    private void removeEdge(String fromId, String toId) {
        List<GraphEdge> edgesFrom = adjacencyList.get(fromId);
        if (edgesFrom != null) {
            edgesFrom.removeIf(e -> e.getTo().getId().equals(toId));
        }
    }

    // ═══════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════
    private void addNode(String id, String name, double lat, double lng,
                         String road, GraphNode.NodeType type) {
        nodes.put(id, new GraphNode(id, name, lat, lng, road, type));
        adjacencyList.putIfAbsent(id, new ArrayList<>());
    }

    private void addBiEdge(String fromId, String toId, double distKm,
                           double speedKph, String roadName, GraphEdge.RoadType type) {
        GraphNode from = nodes.get(fromId);
        GraphNode to   = nodes.get(toId);
        if (from == null || to == null) {
            log.warn("addBiEdge skipped — node not found: {} or {}", fromId, toId);
            return;
        }
        adjacencyList.get(fromId).add(new GraphEdge(from, to, distKm, speedKph, roadName, type));
        adjacencyList.get(toId).add(new GraphEdge(to, from, distKm, speedKph, roadName, type));
    }

    public void addTemporaryNode(GraphNode tempNode, int connectToNearest) {
        nodes.put(tempNode.getId(), tempNode);
        adjacencyList.putIfAbsent(tempNode.getId(), new ArrayList<>());
        nodes.values().stream()
                .filter(n -> !n.getId().equals(tempNode.getId()))
                .sorted(Comparator.comparingDouble(n -> haversineKm(
                        tempNode.getLatitude(), tempNode.getLongitude(),
                        n.getLatitude(), n.getLongitude())))
                .limit(connectToNearest)
                .forEach(nearest -> {
                    double dist = haversineKm(
                            tempNode.getLatitude(), tempNode.getLongitude(),
                            nearest.getLatitude(), nearest.getLongitude());
                    addBiEdge(tempNode.getId(), nearest.getId(),
                            dist, 30.0, "Dynamic Connector", GraphEdge.RoadType.COLLECTOR);
                });
        log.debug("Temporary node '{}' added", tempNode.getId());
    }

    public void removeTemporaryNode(String nodeId) {
        nodes.remove(nodeId);
        adjacencyList.remove(nodeId);
        adjacencyList.values().forEach(edges ->
                edges.removeIf(e -> e.getTo().getId().equals(nodeId)));
    }

    public static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public Map<String, GraphNode>       getNodes()         { return Collections.unmodifiableMap(nodes); }
    public Map<String, List<GraphEdge>> getAdjacencyList() { return Collections.unmodifiableMap(adjacencyList); }

    public GraphNode nearestNode(double lat, double lng) {
        return nodes.values().stream()
                .min(Comparator.comparingDouble(n ->
                        haversineKm(lat, lng, n.getLatitude(), n.getLongitude())))
                .orElseThrow(() -> new RuntimeException("Graph has no nodes"));
    }
}