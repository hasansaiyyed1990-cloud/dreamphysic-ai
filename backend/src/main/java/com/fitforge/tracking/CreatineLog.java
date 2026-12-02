package com.fitforge.tracking;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Creatine intake per user per day. Independent of water/diet rows, so its history survives their edits. */
@Entity
@Table(name = "creatine_logs",
        uniqueConstraints = @UniqueConstraint(name = "uk_creatine_user_date", columnNames = {"user_id", "log_date"}),
        indexes = @Index(name = "idx_creatine_user_date", columnList = "user_id,log_date"))
public class CreatineLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "log_date", nullable = false) private LocalDate logDate;
    @Column(nullable = false) private boolean taken;
    @Column(name = "dose_g", nullable = false) private double doseG;

    protected CreatineLog() {}

    public CreatineLog(Long userId, LocalDate date, boolean taken, double doseG) {
        this.userId = userId;
        this.logDate = date;
        this.taken = taken;
        this.doseG = doseG;
    }

    public void apply(boolean taken, double doseG) {
        this.taken = taken;
        this.doseG = doseG;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public LocalDate getLogDate() { return logDate; }
    public boolean isTaken() { return taken; }
    public double getDoseG() { return doseG; }
}
