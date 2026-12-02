package com.fitforge.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CreatineLogRepository extends JpaRepository<CreatineLog, Long> {
    Optional<CreatineLog> findByUserIdAndLogDate(Long userId, LocalDate date);
    List<CreatineLog> findByUserIdAndLogDateBetweenOrderByLogDateAsc(Long userId, LocalDate from, LocalDate to);
}
