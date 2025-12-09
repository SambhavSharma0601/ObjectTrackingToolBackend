package com.objecttracking.controller;

import com.objecttracking.dto.DetectionResult;
import com.objecttracking.model.DetectedObject;
import com.objecttracking.repository.DetectedObjectRepository;
import com.objecttracking.service.ObjectDetectionService;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api")
@AllArgsConstructor
@CrossOrigin(origins = "${FRONTEND_URL:http://localhost:3000}")
public class ObjectTrackingController {

    private final ObjectDetectionService detectionService;
    private final DetectedObjectRepository repository;

    /**
     * Receive a frame from the frontend (base64 image)
     */
    @PostMapping("/video/frame")
    public ResponseEntity<DetectionResult> processFrame(@RequestBody Map<String, String> body) {

        String frameBase64 = body.get("frame");
        if (frameBase64 == null || frameBase64.isEmpty()) {
            return ResponseEntity.badRequest().body(null);
        }

        DetectionResult result = detectionService.detectObjectsFromBase64(frameBase64);
        return ResponseEntity.ok(result);
    }

    /**
     * Get recent detections
     */
    @GetMapping("/detections/recent")
    public ResponseEntity<List<DetectedObject>> getRecentDetections(
            @RequestParam(defaultValue = "24") int hours) {

        LocalDateTime since = LocalDateTime.now().minusHours(hours);
        List<DetectedObject> detections = repository.findRecentDetections(since);

        return ResponseEntity.ok(detections);
    }

    /**
     * Get all alert-triggered detections
     */
    @GetMapping("/detections/alerts")
    public ResponseEntity<List<DetectedObject>> getAlerts() {
        return ResponseEntity.ok(repository.findByAlertTriggeredTrue());
    }

    /**
     * Object statistics (count per object)
     */
    @GetMapping("/detections/statistics")
    public ResponseEntity<Map<String, Long>> getStatistics() {

        List<Object[]> stats = repository.getDetectionStatistics();
        Map<String, Long> result = new HashMap<>();

        stats.forEach(stat ->
                result.put((String) stat[0], (Long) stat[1])
        );

        return ResponseEntity.ok(result);
    }

    /**
     * Update alert objects
     */
    @PostMapping("/config/alert-objects")
    public ResponseEntity<Map<String, String>> setAlertObjects(@RequestBody Set<String> objects) {
        detectionService.setAlertObjects(objects);
        return ResponseEntity.ok(Map.of("status", "alert objects updated"));
    }

    /**
     * Update confidence threshold
     */
    @PostMapping("/config/confidence")
    public ResponseEntity<Map<String, String>> setConfidenceThreshold(@RequestBody Map<String, Double> config) {

        Double threshold = config.get("threshold");

        if (threshold != null && threshold >= 0 && threshold <= 1) {
            detectionService.setConfidenceThreshold(threshold);
            return ResponseEntity.ok(Map.of("status", "confidence threshold updated"));
        }

        return ResponseEntity.badRequest().body(Map.of("error", "Invalid threshold value"));
    }

    /**
     * Delete a specific detection
     */
    @DeleteMapping("/detections/{id}")
    public ResponseEntity<Void> deleteDetection(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Clear all detection logs
     */
    @DeleteMapping("/detections/clear")
    public ResponseEntity<Map<String, String>> clearAllDetections() {
        repository.deleteAll();
        return ResponseEntity.ok(Map.of("status", "all detections cleared"));
    }
}