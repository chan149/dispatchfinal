package com.panabo.dispatch.controller;

import com.panabo.dispatch.model.Incident;
import com.panabo.dispatch.model.Station;
import com.panabo.dispatch.service.IncidentService;
import com.panabo.dispatch.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class DispatchController {

    @Autowired
    private StationService stationService;

    @Autowired
    private IncidentService incidentService;

    // ─── STATIONS ────────────────────────────────────────────────

    @GetMapping("/stations")
    public ResponseEntity<List<Station>> getAllStations() {
        return ResponseEntity.ok(stationService.getAllStations());
    }

    @GetMapping("/stations/{id}")
    public ResponseEntity<Station> getStationById(@PathVariable Long id) {
        return stationService.getStationById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/stations/type/{type}")
    public ResponseEntity<List<Station>> getStationsByType(@PathVariable String type) {
        return ResponseEntity.ok(stationService.getStationsByType(type));
    }

    // ─── INCIDENTS ───────────────────────────────────────────────

    @GetMapping("/incidents")
    public ResponseEntity<List<Incident>> getAllIncidents() {
        return ResponseEntity.ok(incidentService.getAllIncidents());
    }

    @GetMapping("/incidents/{id}")
    public ResponseEntity<Incident> getIncidentById(@PathVariable Long id) {
        return incidentService.getIncidentById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/incidents")
    public ResponseEntity<Incident> createIncident(@RequestBody Incident incident) {
        return ResponseEntity.ok(incidentService.createIncident(incident));
    }

    @GetMapping("/incidents/status/{status}")
    public ResponseEntity<List<Incident>> getIncidentsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(incidentService.getIncidentsByStatus(status));
    }

    // ─── DISPATCH ────────────────────────────────────────────────

    /**
     * Dispatch a station unit to an incident.
     * Body: { "stationId": 1 }
     */
    @PostMapping("/incidents/{incidentId}/dispatch")
    public ResponseEntity<?> dispatchToIncident(
            @PathVariable Long incidentId,
            @RequestBody Map<String, Long> body) {
        try {
            Long stationId = body.get("stationId");
            Incident updated = incidentService.dispatchIncident(incidentId, stationId);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/incidents/{incidentId}/resolve")
    public ResponseEntity<?> resolveIncident(@PathVariable Long incidentId) {
        try {
            Incident updated = incidentService.resolveIncident(incidentId);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ─── HEALTH CHECK ────────────────────────────────────────────

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "system", "Panabo City Emergency Dispatch System"
        ));
    }
}