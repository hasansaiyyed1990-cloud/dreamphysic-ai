package com.fitforge.tracking;

import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * Per-user, per-day water and manual-protein record. Protein eaten through the Diet module is
 * never copied here: it is summed from food_diary_entries on read, so a meal can never be counted twice.
 * The three target values are a snapshot taken when the day is first written, so changing targets
 * later does not rewrite history.
 */
@Entity
@Table(name = "daily_tracking_days",
        uniqueConstraints = @UniqueConstraint(name = "uk_tracking_user_date", columnNames = {"user_id", "tracking_date"}),
        indexes = @Index(name = "idx_tracking_user_date", columnList = "user_id,tracking_date"))
public class DailyTrackingDay {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "tracking_date", nullable = false) private LocalDate trackingDate;
    @Column(name = "water_ml", nullable = false) private int waterMl;
    @Column(name = "manual_protein_g", nullable = false) private double manualProteinG;
    @Column(name = "water_target_ml", nullable = false) private int waterTargetMl;
    @Column(name = "protein_target_g", nullable = false) private double proteinTargetG;
    @Column(name = "creatine_target_g", nullable = false) private double creatineTargetG;

    protected DailyTrackingDay() {}

    public DailyTrackingDay(Long userId, LocalDate date, TrackingDtos.TargetsSnapshot snapshot) {
        this.userId = userId;
        this.trackingDate = date;
        snapshotTargets(snapshot);
    }

    public void snapshotTargets(TrackingDtos.TargetsSnapshot snapshot) {
        this.waterTargetMl = snapshot.waterTargetMl();
        this.proteinTargetG = snapshot.proteinTargetG();
        this.creatineTargetG = snapshot.creatineTargetG();
    }

    public void setWaterMl(int ml) { this.waterMl = ml; }
    public void setManualProteinG(double grams) { this.manualProteinG = grams; }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public LocalDate getTrackingDate() { return trackingDate; }
    public int getWaterMl() { return waterMl; }
    public double getManualProteinG() { return manualProteinG; }
    public int getWaterTargetMl() { return waterTargetMl; }
    public double getProteinTargetG() { return proteinTargetG; }
    public double getCreatineTargetG() { return creatineTargetG; }
    public TrackingDtos.TargetsSnapshot snapshot() { return new TrackingDtos.TargetsSnapshot(waterTargetMl, proteinTargetG, creatineTargetG); }
}
