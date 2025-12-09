package com.objecttracking.model;

/**
 * Created by Sambhav Sharma on 11/4/25.
 */

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "detected_objects")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class DetectedObject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String objectType;

    @Column(nullable = false)
    private Double confidence;

    @Column(nullable = false)
    private LocalDateTime detectedAt;

    private Integer boundingBoxX;
    private Integer boundingBoxY;
    private Integer boundingBoxWidth;
    private Integer boundingBoxHeight;

    @Column(length = 1000)
    private String imageSnapshot;

    @Column(nullable = false)
    private Boolean alertTriggered;

    public DetectedObject(String objectType, Double confidence, LocalDateTime detectedAt,
                          Integer x, Integer y, Integer width, Integer height, Boolean alertTriggered) {
        this.objectType = objectType;
        this.confidence = confidence;
        this.detectedAt = detectedAt;
        this.boundingBoxX = x;
        this.boundingBoxY = y;
        this.boundingBoxWidth = width;
        this.boundingBoxHeight = height;
        this.alertTriggered = alertTriggered;
    }

}
