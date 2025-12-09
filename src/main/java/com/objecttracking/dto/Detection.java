package com.objecttracking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Detection {
    private String objectType;
    private double confidence;
    private BoundingBox boundingBox;
}
