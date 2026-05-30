package com.panabo.dispatch.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;

import com.panabo.dispatch.model.Incident;

@Service
public class IncidentService {

    private final List<Incident> incidents = new ArrayList<>();
    private final AtomicLong idCounter = new AtomicLong(4);

    public IncidentService() {
        initializeSampleIncidents();
    }

    private void initializeSampleIncidents() {
        Incident i1 = new Incident(
            1L, "FIRE", "HIGH",
            "Structure fire at Panabo Public Market, 2nd floor stalls engulfed",
            "Panabo Public Market, Quezon St, Panabo City",
            7.3095, 125.6855
        );
        i1.setStatus("PENDING");
        i1.setReporterName("Maria Santos");
        i1.setReporterContact("09171234567");
        incidents.add(i1);

        Incident i2 = new Incident(
            2L, "ACCIDENT", "CRITICAL",
            "Multi-vehicle collision on Davao-Agusan Highway near km 47, casualties reported",
            "Davao-Agusan Highway km 47, Brgy. Gredu, Panabo City",
            7.3062, 125.6810
        );
        i2.setStatus("DISPATCHED");
        i2.setAssignedStationId(4L);
        i2.setDispatchedAt(LocalDateTime.now().minusMinutes(8));
        i2.setReporterName("Juan dela Cruz");
        i2.setReporterContact("09189876543");
        incidents.add(i2);

        Incident i3 = new Incident(
            3L, "MEDICAL", "MEDIUM",
            "Unconscious elderly patient, suspected stroke, needs immediate ambulance",
            "Brgy. San Francisco, Panabo City",
            7.3025, 125.6772
        );
        i3.setStatus("PENDING");
        i3.setReporterName("Liza Reyes");
        i3.setReporterContact("09206543210");
        incidents.add(i3);
    }

    public List<Incident> getAllIncidents() { return incidents; }

    public Optional<Incident> getIncidentById(Long id) {
        return incidents.stream()
                .filter(i -> i.getId().equals(id))
                .findFirst();
    }

    public Incident createIncident(Incident incident) {
        incident.setId(idCounter.getAndIncrement());
        incident.setReportedAt(LocalDateTime.now());
        if (incident.getStatus() == null) incident.setStatus("PENDING");
        incidents.add(incident);
        return incident;
    }

    public Incident dispatchIncident(Long incidentId, Long stationId) {
        Optional<Incident> opt = getIncidentById(incidentId);
        if (opt.isPresent()) {
            Incident incident = opt.get();
            incident.setStatus("DISPATCHED");
            incident.setAssignedStationId(stationId);
            incident.setDispatchedAt(LocalDateTime.now());
            return incident;
        }
        throw new RuntimeException("Incident not found: " + incidentId);
    }

    public Incident resolveIncident(Long incidentId) {
        Optional<Incident> opt = getIncidentById(incidentId);
        if (opt.isPresent()) {
            opt.get().setStatus("RESOLVED");
            return opt.get();
        }
        throw new RuntimeException("Incident not found: " + incidentId);
    }

    public List<Incident> getIncidentsByStatus(String status) {
        return incidents.stream()
                .filter(i -> i.getStatus().equalsIgnoreCase(status))
                .toList();
    }
}