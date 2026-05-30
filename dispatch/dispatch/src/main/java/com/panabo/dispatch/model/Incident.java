package com.panabo.dispatch.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

public class Incident {
    private Long id;
    private String type;
    private String severity;
    private String priority;           // LOW, MEDIUM, HIGH, CRITICAL (for auto‑escalation)
    private String status;
    private String description;
    private String address;
    private double latitude;
    private double longitude;
    private String reporterName;
    private String reporterContact;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime reportedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime dispatchedAt;

    private LocalDateTime pendingSince;   // when status became PENDING (for escalation)

    private Long assignedStationId;

    public Incident() {
        this.reportedAt = LocalDateTime.now();
        this.status = "PENDING";
    }

    public Incident(Long id, String type, String severity, String description,
                    String address, double latitude, double longitude) {
        this();
        this.id = id; this.type = type; this.severity = severity;
        this.description = description; this.address = address;
        this.latitude = latitude; this.longitude = longitude;
    }

    // Getters and setters (add missing ones)
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }
    public String getReporterContact() { return reporterContact; }
    public void setReporterContact(String reporterContact) { this.reporterContact = reporterContact; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public void setReportedAt(LocalDateTime reportedAt) { this.reportedAt = reportedAt; }
    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime dispatchedAt) { this.dispatchedAt = dispatchedAt; }
    public LocalDateTime getPendingSince() { return pendingSince; }
    public void setPendingSince(LocalDateTime pendingSince) { this.pendingSince = pendingSince; }
    public Long getAssignedStationId() { return assignedStationId; }
    public void setAssignedStationId(Long assignedStationId) { this.assignedStationId = assignedStationId; }
}