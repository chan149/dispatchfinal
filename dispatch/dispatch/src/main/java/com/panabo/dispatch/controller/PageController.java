package com.panabo.dispatch.controller;

import com.panabo.dispatch.service.IncidentService;
import com.panabo.dispatch.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @Autowired
    private StationService stationService;

    @Autowired
    private IncidentService incidentService;

    /**
     * Main dispatch dashboard — serves the Leaflet.js map view.
     */
    @GetMapping("/")
    public String index(Model model) {
        var allIncidents = incidentService.getAllIncidents();
        model.addAttribute("stations", stationService.getAllStations());
        model.addAttribute("incidents", allIncidents);
        model.addAttribute("pendingCount",
                allIncidents.stream().filter(i -> "PENDING".equals(i.getStatus())).count());
        model.addAttribute("dispatchedCount",
                allIncidents.stream().filter(i -> "DISPATCHED".equals(i.getStatus())).count());
        return "index";
    }
}
