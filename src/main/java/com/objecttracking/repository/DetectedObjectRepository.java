package com.objecttracking.repository;

/**
 * Created by Sambhav Sharma on 11/4/25.
 */
import com.objecttracking.model.DetectedObject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DetectedObjectRepository extends JpaRepository<DetectedObject, Long> {

    List<DetectedObject> findByDetectedAtBetween(LocalDateTime start, LocalDateTime end);

    List<DetectedObject> findByObjectType(String objectType);

    List<DetectedObject> findByAlertTriggeredTrue();

    @Query("SELECT d FROM DetectedObject d WHERE d.detectedAt >= :since ORDER BY d.detectedAt DESC")
    List<DetectedObject> findRecentDetections(LocalDateTime since);

    @Query("SELECT d.objectType, COUNT(d) as count FROM DetectedObject d GROUP BY d.objectType")
    List<Object[]> getDetectionStatistics();
}