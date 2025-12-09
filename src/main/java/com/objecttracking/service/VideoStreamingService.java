package com.objecttracking.service;

import com.objecttracking.dto.DetectionResult;
import com.objecttracking.model.DetectedObject;
import com.objecttracking.repository.DetectedObjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoStreamingService {

    private final ObjectDetectionService detectionService;
    private final SimpMessagingTemplate messagingTemplate;
    private final DetectedObjectRepository repository;

    private final AtomicBoolean isStreaming = new AtomicBoolean(false);

    public void startStreaming() {
        isStreaming.set(true);
        log.info("Frontend video streaming started");
    }

    public void stopStreaming() {
        isStreaming.set(false);
        log.info("Frontend video streaming stopped");
    }

    public boolean isStreaming() {
        return isStreaming.get();
    }

    /**
     * Frontend sends Base64 frames here
     */
    public void handleIncomingFrame(String base64Frame) {
        if (!isStreaming.get()) return;

        try {
            // FIX #1 — Correct method name
            DetectionResult result = detectionService.detectObjectsFromBase64(base64Frame);

            if (result == null) return;

            // Send processed frame to WebSocket subscribers
            messagingTemplate.convertAndSend("/topic/video", result);

            // Save detections + alerts
            if (result.isAlertTriggered() && result.getDetections() != null) {
                saveDetections(result);
                sendAlert(result);
            }

        } catch (Exception e) {
            log.error("Error processing incoming frame", e);
        }
    }

    private void saveDetections(DetectionResult result) {
        result.getDetections().forEach(d -> {
            DetectedObject obj = new DetectedObject(
                    d.getObjectType(),
                    d.getConfidence(),
                    result.getTimestamp(),
                    d.getBoundingBox().getX(),
                    d.getBoundingBox().getY(),
                    d.getBoundingBox().getWidth(),
                    d.getBoundingBox().getHeight(),
                    true
            );
            repository.save(obj);
        });
    }

    private void sendAlert(DetectionResult result) {
        result.getDetections().forEach(d -> {
            if (d.getConfidence() >= 0.5) {
                com.objecttracking.dto.AlertMessage alert =
                        new com.objecttracking.dto.AlertMessage(
                                "Detected " + d.getObjectType()
                                        + " with " + String.format("%.1f", d.getConfidence() * 100) + "% confidence",
                                d.getObjectType(),
                                d.getConfidence(),
                                LocalDateTime.now(),
                                "HIGH"
                        );
                messagingTemplate.convertAndSend("/topic/alerts", alert);
            }
        });
    }
}