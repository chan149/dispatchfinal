package com.panabo.dispatch.service;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.panabo.dispatch.graph.DijkstraAlgorithm;
import com.panabo.dispatch.graph.DijkstraResult;
import com.panabo.dispatch.graph.GraphNode;
import com.panabo.dispatch.graph.PanaboCityGraph;
import com.panabo.dispatch.model.Incident;
import com.panabo.dispatch.model.Station;

@Service
public class DijkstraService {

    private static final Logger log = LoggerFactory.getLogger(DijkstraService.class);

    private final PanaboCityGraph graph;
    private final DijkstraAlgorithm dijkstra;

    @Autowired
    public DijkstraService(PanaboCityGraph graph) {
        this.graph = graph;
        this.dijkstra = new DijkstraAlgorithm(graph.getAdjacencyList());
    }

    public DijkstraResult findRoute(Station station, Incident incident) {
        log.info("Routing: '{}' to incident #{}", station.getName(), incident.getId());

        GraphNode stationNode = graph.nearestNode(
                station.getLatitude(), station.getLongitude());

        String tempId = "INC_" + incident.getId() + "_" + System.currentTimeMillis();
        GraphNode incidentNode = new GraphNode(
                tempId,
                "Incident #" + incident.getId(),
                incident.getLatitude(),
                incident.getLongitude(),
                "Incident Site",
                GraphNode.NodeType.INCIDENT
        );

        graph.addTemporaryNode(incidentNode, 3);

        try {
            DijkstraResult result = dijkstra.findShortestPath(
                    stationNode.getId(),
                    tempId,
                    graph.getNodes()
            );
            if (result.isReachable()) {
                log.info("Route found: {}", result.getSummary());
            } else {
                log.warn("No route found.");
            }
            return result;
        } finally {
            graph.removeTemporaryNode(tempId);
        }
    }

    // Public method to find shortest path between two node IDs
    public DijkstraResult findShortestPath(String fromNodeId, String toNodeId) {
        log.info("Dijkstra shortest path: {} → {}", fromNodeId, toNodeId);
        return dijkstra.findShortestPath(fromNodeId, toNodeId, graph.getNodes());
    }

    public DijkstraResult findRouteByCoords(double fromLat, double fromLng,
                                            double toLat, double toLng) {
        GraphNode fromNode = graph.nearestNode(fromLat, fromLng);
        GraphNode toNode   = graph.nearestNode(toLat, toLng);

        log.info("Coord route: '{}' to '{}'", fromNode.getName(), toNode.getName());

        return dijkstra.findShortestPath(
                fromNode.getId(),
                toNode.getId(),
                graph.getNodes()
        );
    }

    public Map.Entry<Station, DijkstraResult> findNearestStation(
            List<Station> stations, Incident incident) {

        Station bestStation = null;
        DijkstraResult bestResult = null;

        String tempId = "INC_" + incident.getId() + "_OPT";
        GraphNode incidentNode = new GraphNode(
                tempId,
                "Incident #" + incident.getId(),
                incident.getLatitude(),
                incident.getLongitude(),
                "Incident Site",
                GraphNode.NodeType.INCIDENT
        );
        graph.addTemporaryNode(incidentNode, 3);

        try {
            for (Station station : stations) {
                GraphNode stationSnap = graph.nearestNode(
                        station.getLatitude(), station.getLongitude());

                DijkstraResult result = dijkstra.findShortestPath(
                        stationSnap.getId(), tempId, graph.getNodes());

                if (result.isReachable()) {
                    if (bestResult == null ||
                            result.getTotalTimeMinutes() < bestResult.getTotalTimeMinutes()) {
                        bestStation = station;
                        bestResult  = result;
                    }
                }
            }
        } finally {
            graph.removeTemporaryNode(tempId);
        }

        if (bestStation == null) return null;
        return Map.entry(bestStation, bestResult);
    }

    public PanaboCityGraph getGraph() {
        return graph;
    }
}