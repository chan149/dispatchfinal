package com.panabo.dispatch.model;

public class Station {
    private Long id;
    private String name;
    private String type;
    private String address;
    private double latitude;
    private double longitude;
    private int availableUnits;
    private int totalUnits;
    private String contactNumber;
    private String status;

    public Station() { this.status = "ACTIVE"; }

    public Station(Long id, String name, String type, String address,
                   double latitude, double longitude, int availableUnits,
                   int totalUnits, String contactNumber) {
        this();
        this.id = id; this.name = name; this.type = type;
        this.address = address; this.latitude = latitude;
        this.longitude = longitude; this.availableUnits = availableUnits;
        this.totalUnits = totalUnits; this.contactNumber = contactNumber;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public int getAvailableUnits() { return availableUnits; }
    public void setAvailableUnits(int availableUnits) { this.availableUnits = availableUnits; }
    public int getTotalUnits() { return totalUnits; }
    public void setTotalUnits(int totalUnits) { this.totalUnits = totalUnits; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}