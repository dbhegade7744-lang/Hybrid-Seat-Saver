package com.seatsaver.model;

import jakarta.persistence.*;

@Entity
@Table(name = "desks")
public class Desk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String deskNumber;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Column(nullable = false)
    private Integer rowIndex;

    @Column(nullable = false)
    private Integer colIndex;

    @Column(nullable = false, length = 60)
    private String zoneLabel;

    @Column(nullable = false, length = 120)
    private String amenities;

    @Column(nullable = false)
    private Boolean active = true;

    public Desk() {}

    public Desk(String deskNumber, Floor floor, Integer rowIndex, Integer colIndex, String zoneLabel, String amenities) {
        this.deskNumber = deskNumber;
        this.floor = floor;
        this.rowIndex = rowIndex;
        this.colIndex = colIndex;
        this.zoneLabel = zoneLabel;
        this.amenities = amenities;
        this.active = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeskNumber() { return deskNumber; }
    public void setDeskNumber(String deskNumber) { this.deskNumber = deskNumber; }
    public Floor getFloor() { return floor; }
    public void setFloor(Floor floor) { this.floor = floor; }
    public Integer getRowIndex() { return rowIndex; }
    public void setRowIndex(Integer rowIndex) { this.rowIndex = rowIndex; }
    public Integer getColIndex() { return colIndex; }
    public void setColIndex(Integer colIndex) { this.colIndex = colIndex; }
    public String getZoneLabel() { return zoneLabel; }
    public void setZoneLabel(String zoneLabel) { this.zoneLabel = zoneLabel; }
    public String getAmenities() { return amenities; }
    public void setAmenities(String amenities) { this.amenities = amenities; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
