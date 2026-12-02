package com.fitforge.tracking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Contracts for the unified daily tracker: water, protein (diet-synced) and creatine. */
public final class TrackingDtos {
    private TrackingDtos() {}

    public record TargetsInput(@Min(0) @Max(20000) int waterTargetMl, @Min(0) @Max(500) double proteinTargetG, @Min(0) @Max(50) double creatineTargetG) {}
    public record Targets(int waterTargetMl, double proteinTargetG, double creatineTargetG, LocalDateTime updatedAt) {}
    /** Targets frozen onto a day so history keeps the goal that was active then. */
    public record TargetsSnapshot(int waterTargetMl, double proteinTargetG, double creatineTargetG) {}
    public record WaterSetInput(@Min(0) @Max(20000) int waterMl) {}
    public record WaterDeltaInput(@Min(-20000) @Max(20000) int deltaMl) {}
    public record ManualProteinInput(@Min(0) @Max(500) double proteinG) {}
    public record CreatineInput(boolean taken, @Min(0) @Max(50) Double doseG) {}
    public record CreatineDay(LocalDate date, boolean taken, double doseG) {}
    public record DaySummary(LocalDate date, int waterMl, int waterTargetMl, int waterPercent,
                             double proteinConsumedG, double proteinFromDietG, double proteinManualG, double proteinTargetG,
                             boolean creatineTaken, double creatineDoseG, double creatineTargetG,
                             TargetsSnapshot targets) {}
    public record History(List<DaySummary> days) {}
}
