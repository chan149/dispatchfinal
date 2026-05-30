package com.panabo.dispatch.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DijkstraAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(DijkstraAlgorithm.class);

    private final Map<String, List<GraphEdge>> adjacencyList;

    public DijkstraAlgorithm(Map<String, List<GraphEdge>> adjacencyList) {
        this.adjacencyList = adjacencyList;
    }

    public DijkstraResult findShortestPath(String sourceId, String targetId,
                                           Map<String, GraphNode> allNodes) {

        log.debug("Dijkstra: {} to {}", sourceId, targetId);

        if (!allNodes.containsKey(sourceId) || !allNodes.containsKey(targetId)) {
            log.warn("Source or target node not found in graph.");
            return new DijkstraResult();
        }

        if (sourceId.equals(targetId)) {
            return new DijkstraResult(
                    List.of(allNodes.get(sourceId)), List.of(), 0.0, 0.0);
        }

        // Initialize distances
        Map<String, Double> dist = new HashMap<>();
        Map<String, GraphEdge> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();

        PriorityQueue<NodeEntry> minHeap = new PriorityQueue<>(
                Comparator.comparingDouble(e -> e.cost)
        );

        for (String id : allNodes.keySet()) {
            dist.put(id, Double.MAX_VALUE);
        }
        dist.put(sourceId, 0.0);
        minHeap.offer(new NodeEntry(sourceId, 0.0));

        // Relaxation loop
        while (!minHeap.isEmpty()) {
            NodeEntry current = minHeap.poll();
            String u = current.nodeId;

            if (u.equals(targetId)) break;
            if (visited.contains(u)) continue;
            visited.add(u);

            List<GraphEdge> neighbors = adjacencyList.getOrDefault(u, Collections.emptyList());
            for (GraphEdge edge : neighbors) {
                String v = edge.getTo().getId();
                double newCost = dist.get(u) + edge.getWeightMinutes();

                if (newCost < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, newCost);
                    prev.put(v, edge);
                    minHeap.offer(new NodeEntry(v, newCost));
                }
            }
        }

        // Check reachability
        if (dist.getOrDefault(targetId, Double.MAX_VALUE) == Double.MAX_VALUE) {
            log.warn("Target '{}' is not reachable from '{}'", targetId, sourceId);
            return new DijkstraResult();
        }

        // Reconstruct path
        LinkedList<GraphNode> pathNodes = new LinkedList<>();
        LinkedList<GraphEdge> pathEdges = new LinkedList<>();
        double totalDistance = 0.0;

        String cursor = targetId;
        while (prev.containsKey(cursor)) {
            GraphEdge edge = prev.get(cursor);
            pathNodes.addFirst(edge.getTo());
            pathEdges.addFirst(edge);
            totalDistance += edge.getDistanceKm();
            cursor = edge.getFrom().getId();
        }
        pathNodes.addFirst(allNodes.get(sourceId));

        double totalTime = dist.get(targetId);
        log.info("Dijkstra complete: {} nodes, {} km, {} min",
                pathNodes.size(), totalDistance, totalTime);

        return new DijkstraResult(
                new ArrayList<>(pathNodes),
                new ArrayList<>(pathEdges),
                totalDistance,
                totalTime
        );
    }

    private static class NodeEntry {
        final String nodeId;
        final double cost;

        NodeEntry(String nodeId, double cost) {
            this.nodeId = nodeId;
            this.cost = cost;
        }
    }
}