package com.fitforge.tracking;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** User-defined custom targets for the unified tracker (water, protein, creatine). */
@Entity
@Table(name = "tracking_targets", uniqueConstraints = @UniqueConstraint(name = "uk_tracking_targets_user", columnNames = "user_id"))
public class TrackingTargets {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "water_target_ml", nullable = false) private int waterTargetMl;
    @Column(name = "protein_target_g", nullable = false) private double proteinTargetG;
    @Column(name = "creatine_target_g", nullable = false) private double creatineTargetG;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    protected TrackingTargets() {}

    public TrackingTargets(Long userId) { this.userId = userId; }

    public void apply(int waterTargetMl, double proteinTargetG, double creatineTargetG) {
        this.waterTargetMl = waterTargetMl;
        this.proteinTargetG = proteinTargetG;
        this.creatineTargetG = creatineTargetG;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public int getWaterTargetMl() { return waterTargetMl; }
    public double getProteinTargetG() { return proteinTargetG; }
    public double getCreatineTargetG() { return creatineTargetG; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public TrackingDtos.TargetsSnapshot snapshot() { return new TrackingDtos.TargetsSnapshot(waterTargetMl, proteinTargetG, creatineTargetG); }
}
