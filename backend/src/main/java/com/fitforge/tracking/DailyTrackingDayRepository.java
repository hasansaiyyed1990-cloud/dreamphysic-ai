package com.fitforge.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyTrackingDayRepository extends JpaRepository<DailyTrackingDay, Long> {
    Optional<DailyTrackingDay> findByUserIdAndTrackingDate(Long userId, LocalDate date);
    List<DailyTrackingDay> findByUserIdAndTrackingDateBetweenOrderByTrackingDateAsc(Long userId, LocalDate from, LocalDate to);
}
