package com.objecttracking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DetectionResult {
    private List<Detection> detections;
    private String frameBase64;
    private LocalDateTime timestamp;
    private boolean alertTriggered;
}

