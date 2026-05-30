package com.panabo.dispatch.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.panabo.dispatch.graph.DijkstraResult;
import com.panabo.dispatch.graph.GraphEdge;
import com.panabo.dispatch.graph.GraphNode;
import com.panabo.dispatch.model.Incident;
import com.panabo.dispatch.model.RouteRequest;
import com.panabo.dispatch.model.RouteResult;
import com.panabo.dispatch.model.Station;
import com.panabo.dispatch.service.DijkstraService;
import com.panabo.dispatch.service.IncidentService;
import com.panabo.dispatch.service.StationService;

@RestController
@RequestMapping("/api/route")
@CrossOrigin(origins = "*")
public class RouteController {

    private static final Logger log = LoggerFactory.getLogger(RouteController.class);

    @Autowired private DijkstraService dijkstraService;
    @Autowired private StationService stationService;
    @Autowired private IncidentService incidentService;

    @PostMapping("/station-to-incident")
    public ResponseEntity<?> routeStationToIncident(@RequestBody Map<String, Long> body) {
        Long stationId = body.get("stationId");
        Long incidentId = body.get("incidentId");

        if (stationId == null || incidentId == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "stationId and incidentId are required"));
        }

        var stOpt = stationService.getStationById(stationId);
        var inOpt = incidentService.getIncidentById(incidentId);

        if (stOpt.isEmpty()) return ResponseEntity.badRequest()
                .body(Map.of("error", "Station not found: " + stationId));
        if (inOpt.isEmpty()) return ResponseEntity.badRequest()
                .body(Map.of("error", "Incident not found: " + incidentId));

        DijkstraResult result = dijkstraService.findRoute(stOpt.get(), inOpt.get());
        RouteResult dto = toDto(result);
        dto.setSelectedStationId(stationId);
        dto.setSelectedStationName(stOpt.get().getName());
        dto.setAvailableUnits(stOpt.get().getAvailableUnits());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/nearest-station")
    public ResponseEntity<?> nearestStationToIncident(@RequestBody Map<String, Long> body) {
        Long incidentId = body.get("incidentId");
        if (incidentId == null) return ResponseEntity.badRequest()
                .body(Map.of("error", "incidentId is required"));

        var inOpt = incidentService.getIncidentById(incidentId);
        if (inOpt.isEmpty()) return ResponseEntity.badRequest()
                .body(Map.of("error", "Incident not found: " + incidentId));

        Incident incident = inOpt.get();
        String incidentType = incident.getType();

        String requiredStationType = mapIncidentTypeToStationType(incidentType);

        List<Station> eligibleStations = stationService.getAllStations().stream()
                .filter(s -> "ACTIVE".equals(s.getStatus()) && s.getAvailableUnits() > 0)
                .filter(s -> s.getType().equals(requiredStationType))
                .collect(Collectors.toList());

        if (eligibleStations.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "reachable", false,
                    "message", "No " + requiredStationType + " station available for this incident"
            ));
        }

        var best = dijkstraService.findNearestStation(eligibleStations, incident);
        if (best == null) {
            return ResponseEntity.ok(Map.of(
                    "reachable", false,
                    "message", "No station can reach the incident (graph unreachable)"
            ));
        }

        RouteResult dto = toDto(best.getValue());
        dto.setSelectedStationId(best.getKey().getId());
        dto.setSelectedStationName(best.getKey().getName());
        dto.setAvailableUnits(best.getKey().getAvailableUnits());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/nearest-station-by-coords")
    public ResponseEntity<?> nearestStationByCoords(@RequestBody Map<String, Object> body) {
        try {
            double lat = ((Number) body.get("lat")).doubleValue();
            double lng = ((Number) body.get("lng")).doubleValue();
            String incidentType = (String) body.get("incidentType");

            String requiredStationType = mapIncidentTypeToStationType(incidentType);

            List<Station> eligibleStations = stationService.getAllStations().stream()
                    .filter(s -> "ACTIVE".equals(s.getStatus()) && s.getAvailableUnits() > 0)
                    .filter(s -> s.getType().equals(requiredStationType))
                    .collect(Collectors.toList());

            if (eligibleStations.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "reachable", false,
                        "message", "No " + requiredStationType + " station available"
                ));
            }

            String tempId = "COORD_" + System.currentTimeMillis();
            GraphNode tempNode = new GraphNode(
                    tempId,
                    "Temporary location",
                    lat, lng,
                    "Incident Site",
                    GraphNode.NodeType.INCIDENT
            );
            dijkstraService.getGraph().addTemporaryNode(tempNode, 3);

            Station bestStation = null;
            DijkstraResult bestResult = null;

            try {
                for (Station station : eligibleStations) {
                    GraphNode stationNode = dijkstraService.getGraph().nearestNode(
                            station.getLatitude(), station.getLongitude());
                    DijkstraResult result = dijkstraService.findShortestPath(
                            stationNode.getId(), tempNode.getId());
                    if (result.isReachable()) {
                        if (bestResult == null || result.getTotalTimeMinutes() < bestResult.getTotalTimeMinutes()) {
                            bestStation = station;
                            bestResult = result;
                        }
                    }
                }
            } finally {
                dijkstraService.getGraph().removeTemporaryNode(tempId);
            }

            if (bestStation == null) {
                return ResponseEntity.ok(Map.of(
                        "reachable", false,
                        "message", "No station can reach this location"
                ));
            }

            RouteResult dto = toDto(bestResult);
            dto.setSelectedStationId(bestStation.getId());
            dto.setSelectedStationName(bestStation.getName());
            dto.setAvailableUnits(bestStation.getAvailableUnits());
            return ResponseEntity.ok(dto);

        } catch (Exception e) {
            log.error("Error in nearestStationByCoords", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    // ========== DISPATCH NEAREST STATION ENDPOINT ==========
    @PostMapping("/incident/{incidentId}/dispatch-nearest")
    public ResponseEntity<?> dispatchNearestStation(@PathVariable Long incidentId) {
        try {
            var inOpt = incidentService.getIncidentById(incidentId);
            if (inOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Incident not found"));
            }
            Incident incident = inOpt.get();
            
            String requiredStationType = mapIncidentTypeToStationType(incident.getType());
            List<Station> eligibleStations = stationService.getAllStations().stream()
                    .filter(s -> "ACTIVE".equals(s.getStatus()) && s.getAvailableUnits() > 0)
                    .filter(s -> s.getType().equals(requiredStationType))
                    .collect(Collectors.toList());
            
            if (eligibleStations.isEmpty()) {
                return ResponseEntity.ok(Map.of("success", false, "message", "No available station of type " + requiredStationType));
            }
            
            var best = dijkstraService.findNearestStation(eligibleStations, incident);
            if (best == null) {
                return ResponseEntity.ok(Map.of("success", false, "message", "No station can reach this incident"));
            }
            
            Station nearest = best.getKey();
            Incident updated = incidentService.dispatchIncident(incidentId, nearest.getId());
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "stationId", nearest.getId(),
                    "stationName", nearest.getName(),
                    "etaMinutes", best.getValue().getTotalTimeMinutes(),
                    "incident", updated
            ));
            
        } catch (Exception e) {
            log.error("Error dispatching nearest station", e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    private String mapIncidentTypeToStationType(String incidentType) {
        switch (incidentType) {
            case "FIRE": return "FIRE";
            case "MEDICAL": return "MEDICAL";
            case "ACCIDENT": return "RESCUE";
            case "CRIME": return "POLICE";
            case "FLOOD": return "RESCUE";
            default: return "RESCUE";
        }
    }

    @PostMapping("/coords")
    public ResponseEntity<?> routeByCoords(@RequestBody RouteRequest req) {
        DijkstraResult result = dijkstraService.findRouteByCoords(
                req.getStationLat(), req.getStationLng(),
                req.getIncidentLat(), req.getIncidentLng());
        return ResponseEntity.ok(toDto(result));
    }

    @GetMapping("/graph/nodes")
    public ResponseEntity<List<Map<String, Object>>> getGraphNodes() {
        List<Map<String, Object>> list = dijkstraService.getGraph().getNodes().values()
                .stream()
                .map(n -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", n.getId());
                    m.put("name", n.getName());
                    m.put("lat", n.getLatitude());
                    m.put("lng", n.getLongitude());
                    m.put("road", n.getRoadName());
                    m.put("type", n.getType().name());
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/graph/edges")
    public ResponseEntity<List<Map<String, Object>>> getGraphEdges() {
        List<Map<String, Object>> list = new ArrayList<>();
        dijkstraService.getGraph().getAdjacencyList().forEach((fromId, edges) ->
            edges.forEach(e -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("from", e.getFrom().getId());
                m.put("to", e.getTo().getId());
                m.put("fromLat", e.getFrom().getLatitude());
                m.put("fromLng", e.getFrom().getLongitude());
                m.put("toLat", e.getTo().getLatitude());
                m.put("toLng", e.getTo().getLongitude());
                m.put("distKm", e.getDistanceKm());
                m.put("timeMin", Math.round(e.getWeightMinutes() * 10.0) / 10.0);
                m.put("road", e.getRoadName());
                m.put("type", e.getRoadType().name());
                list.add(m);
            })
        );
        return ResponseEntity.ok(list);
    }

    // ========== SIMPLIFY WAYPOINTS FOR OSRM ==========
    private List<double[]> simplifyWaypoints(List<GraphNode> path) {
        List<double[]> simple = new ArrayList<>();
        if (path.isEmpty()) return simple;
        // Always include start
        simple.add(new double[]{path.get(0).getLatitude(), path.get(0).getLongitude()});
        if (path.size() == 1) return simple;
        
        String lastRoad = path.get(0).getRoadName();
        for (int i = 1; i < path.size() - 1; i++) {
            GraphNode node = path.get(i);
            if (!node.getRoadName().equals(lastRoad)) {
                // road change – add this node as a turning point
                simple.add(new double[]{node.getLatitude(), node.getLongitude()});
                lastRoad = node.getRoadName();
            }
        }
        // Always include end
        simple.add(new double[]{path.get(path.size()-1).getLatitude(), path.get(path.size()-1).getLongitude()});
        return simple;
    }

    private RouteResult toDto(DijkstraResult result) {
    RouteResult dto = new RouteResult();
    dto.setReachable(result.isReachable());
    dto.setSummary(result.getSummary());

    if (result.isReachable()) {
        dto.setTotalDistanceKm(
                Math.round(result.getTotalDistanceKm() * 100.0) / 100.0);
        dto.setTotalTimeMinutes(
                Math.round(result.getTotalTimeMinutes() * 10.0) / 10.0);

        // ✅ SEND ONLY START AND END – let OSRM find the real road route
        List<double[]> waypoints = new ArrayList<>();
        List<GraphNode> path = result.getPath();
        if (!path.isEmpty()) {
            // start point
            waypoints.add(new double[]{path.get(0).getLatitude(), path.get(0).getLongitude()});
            // end point
            waypoints.add(new double[]{path.get(path.size()-1).getLatitude(), path.get(path.size()-1).getLongitude()});
        }
        dto.setWaypoints(waypoints);

        // rest unchanged (roads, edgeDetails, etc.)
        List<String> roads = result.getEdges().stream()
                .map(GraphEdge::getRoadName)
                .distinct()
                .collect(Collectors.toList());
        dto.setRoadSegments(roads);

        List<RouteResult.EdgeDetail> edgeDetails = new ArrayList<>();
        double cumulative = 0;
        for (GraphEdge edge : result.getEdges()) {
            double time = edge.getWeightMinutes();
            cumulative += time;
            edgeDetails.add(new RouteResult.EdgeDetail(
                    edge.getRoadName(),
                    edge.getDistanceKm(),
                    time,
                    cumulative
            ));
        }
        dto.setEdgeDetails(edgeDetails);
    }
    return dto;
}
}