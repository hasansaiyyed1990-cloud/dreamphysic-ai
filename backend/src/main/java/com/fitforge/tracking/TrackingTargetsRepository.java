package com.fitforge.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrackingTargetsRepository extends JpaRepository<TrackingTargets, Long> {
    Optional<TrackingTargets> findByUserId(Long userId);
}
