package com.seatsaver.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "floor_plans", uniqueConstraints = {
    @UniqueConstraint(name = "uk_floor_plan_date", columnNames = {"floor_id", "planDate"})
})
public class FloorPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Column(nullable = false)
    private LocalDate planDate;

    @Column(nullable = false)
    private Boolean isOpen = true;

    @Column(length = 100)
    private String decidedByName;

    @Column(length = 255)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public FloorPlan() {}

    public FloorPlan(Floor floor, LocalDate planDate, Boolean isOpen, String decidedByName, String notes) {
        this.floor = floor;
        this.planDate = planDate;
        this.isOpen = isOpen;
        this.decidedByName = decidedByName;
        this.notes = notes;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Floor getFloor() { return floor; }
    public void setFloor(Floor floor) { this.floor = floor; }
    public LocalDate getPlanDate() { return planDate; }
    public void setPlanDate(LocalDate planDate) { this.planDate = planDate; }
    public Boolean getIsOpen() { return isOpen; }
    public void setIsOpen(Boolean isOpen) { this.isOpen = isOpen; }
    public String getDecidedByName() { return decidedByName; }
    public void setDecidedByName(String decidedByName) { this.decidedByName = decidedByName; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
