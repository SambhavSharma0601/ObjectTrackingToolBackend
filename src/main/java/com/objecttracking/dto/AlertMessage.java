package com.objecttracking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertMessage {
    private String message;
    private String objectType;
    private double confidence;
    private LocalDateTime timestamp;
    private String severity;
}
