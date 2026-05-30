package com.panabo.dispatch.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.panabo.dispatch.model.Station;

@Service
public class StationService {

    private final List<Station> stations = new ArrayList<>();

    public StationService() {
        initializeStations();
    }

    private void initializeStations() {
        // ========== ORIGINAL 6 STATIONS ==========
        stations.add(new Station(1L, "BFP Panabo City Fire Station", "FIRE",
                "Quezon St, Panabo City", 7.3084, 125.6847, 4, 6, "(084) 628-0111"));
        stations.add(new Station(2L, "PNP Panabo City Police Station", "POLICE",
                "J.P. Laurel Ave, Panabo City", 7.3076, 125.6830, 8, 12, "(084) 628-0222"));
        stations.add(new Station(3L, "Panabo City Community Hospital", "MEDICAL",
                "National Highway, Panabo City", 7.3102, 125.6868, 3, 5, "(084) 628-0333"));
        stations.add(new Station(4L, "PDRRMO Rescue Station - Panabo", "RESCUE",
                "Davao-Agusan Highway, Panabo City", 7.3055, 125.6795, 5, 8, "(084) 628-0444"));
        stations.add(new Station(5L, "BFP Sub-Station - Sto. Tomas", "FIRE",
                "Sto. Tomas, Panabo City", 7.3140, 125.6910, 2, 4, "(084) 628-0555"));
        stations.add(new Station(6L, "PNP Precinct - San Francisco", "POLICE",
                "San Francisco, Panabo City", 7.3020, 125.6760, 4, 6, "(084) 628-0666"));

        // ========== ADDITIONAL 14 STATIONS (IDs 7–20) ==========
        // FIRE stations (2 more)
        stations.add(new Station(7L, "BFP Fire Station - Gredu", "FIRE",
                "Brgy. Gredu, Panabo City", 7.3048, 125.6792, 3, 4, "(084) 628-0777"));
        stations.add(new Station(8L, "BFP Fire Station - Tibungco", "FIRE",
                "Tibungco, Panabo City", 7.2998, 125.6703, 2, 3, "(084) 628-0888"));

        // MEDICAL stations (3 more)
        stations.add(new Station(9L, "Panabo Medical & Rescue Center", "MEDICAL",
                "Quezon St Extension, Panabo City", 7.3105, 125.6858, 2, 3, "(084) 628-0999"));
        stations.add(new Station(10L, "San Francisco Rural Health Unit", "MEDICAL",
                "Brgy. San Francisco, Panabo City", 7.3015, 125.6765, 1, 2, "(084) 628-1001"));
        stations.add(new Station(11L, "Sto. Tomas Health Clinic", "MEDICAL",
                "Sto. Tomas, Panabo City", 7.3155, 125.6920, 1, 2, "(084) 628-1002"));

        // POLICE stations (3 more)
        stations.add(new Station(12L, "PNP Sub-Station - New Visayas", "POLICE",
                "Brgy. New Visayas, Panabo City", 7.2950, 125.6720, 3, 5, "(084) 628-1003"));
        stations.add(new Station(13L, "PNP Substation - Tibungco", "POLICE",
                "Tibungco, Panabo City", 7.2985, 125.6710, 2, 3, "(084) 628-1004"));
        stations.add(new Station(14L, "Highway Patrol - Panabo", "POLICE",
                "Davao-Agusan Highway km 45", 7.3025, 125.6775, 4, 4, "(084) 628-1005"));

        // RESCUE stations (4 more)
        stations.add(new Station(15L, "Rescue Unit - Salvation", "RESCUE",
                "Salvation, Panabo City", 7.3120, 125.6895, 2, 2, "(084) 628-1006"));
        stations.add(new Station(16L, "Barangay Rescue - San Francisco", "RESCUE",
                "Brgy. San Francisco Proper", 7.3005, 125.6778, 1, 2, "(084) 628-1007"));
        stations.add(new Station(17L, "Coast Guard Auxiliary - Panabo", "RESCUE",
                "Port Area, Panabo City", 7.3090, 125.6890, 2, 4, "(084) 628-1008"));
        stations.add(new Station(18L, "Red Cross - Panabo Chapter", "RESCUE",
                "Quezon St, Panabo City", 7.3088, 125.6845, 3, 5, "(084) 628-1009"));

        // Extra: Mixed / Emergency Command (2 stations)
        stations.add(new Station(19L, "City Disaster Command Center", "RESCUE",
                "City Hall Complex, Panabo", 7.3080, 125.6855, 4, 6, "(084) 628-1010"));
        stations.add(new Station(20L, "Private Ambulance - St. John", "MEDICAL",
                "National Highway, Panabo", 7.3110, 125.6870, 2, 2, "(084) 628-1011"));
    }

    public List<Station> getAllStations() { return stations; }

    public Optional<Station> getStationById(Long id) {
        return stations.stream().filter(s -> s.getId().equals(id)).findFirst();
    }

    public List<Station> getStationsByType(String type) {
        return stations.stream()
                .filter(s -> s.getType().equalsIgnoreCase(type))
                .toList();
    }

    public Station updateStationStatus(Long id, String status) {
        Optional<Station> opt = getStationById(id);
        if (opt.isPresent()) {
            opt.get().setStatus(status);
            return opt.get();
        }
        throw new RuntimeException("Station not found: " + id);
    }
}