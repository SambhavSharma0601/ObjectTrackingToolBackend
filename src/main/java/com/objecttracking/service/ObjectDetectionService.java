package com.objecttracking.service;

import ai.djl.Application;
import ai.djl.MalformedModelException;
import ai.djl.inference.Predictor;
import ai.djl.modality.cv.output.DetectedObjects;
import ai.djl.modality.cv.output.DetectedObjects.DetectedObject;
import ai.djl.modality.cv.output.Rectangle;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.ImageFactory;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelNotFoundException;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import com.objecttracking.dto.DetectionResult;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class ObjectDetectionService {

    private ZooModel<Image, DetectedObjects> model;
    private Predictor<Image, DetectedObjects> predictor;

    // User configurable
    private final Set<String> alertObjects =
            new HashSet<>(Arrays.asList("person", "car", "truck", "dog", "cat"));

    private double confidenceThreshold = 0.5;

    static {
        nu.pattern.OpenCV.loadLocally();
    }

    @PostConstruct
    public void init() throws ModelNotFoundException, MalformedModelException, IOException {

        Criteria<Image, DetectedObjects> criteria = Criteria.builder()
                .optApplication(Application.CV.OBJECT_DETECTION)
                .setTypes(Image.class, DetectedObjects.class)
                .optEngine("PyTorch")                 // GPU if available
                .optFilter("backbone", "resnet50")    // Faster model
                .optProgress(new ProgressBar())
                .build();

        model = criteria.loadModel();
        predictor = model.newPredictor();

        log.info("Object Detection Model loaded successfully");
    }


    // ====================== MAIN LOGIC ====================== //

    /**
     * Process frontend webcam base64 frame
     */
    public DetectionResult detectObjectsFromBase64(String base64Frame) {

        try {
            Mat frame = base64ToMat(base64Frame);
            if (frame == null || frame.empty()) {
                log.warn("⚠ Received empty/invalid frame from frontend");
                return null;
            }

            Image djlImage = matToDjlImage(frame);
            DetectedObjects detections = predictor.predict(djlImage);

            // Draw detections on frame
            Mat annotated = drawDetections(frame, detections);

            String processedBase64 = matToBase64(annotated);
            boolean alertTriggered = checkForAlerts(detections);

            DetectionResult result = new DetectionResult();
            result.setFrameBase64("data:image/jpeg;base64," + processedBase64);
            result.setTimestamp(LocalDateTime.now());
            result.setAlertTriggered(alertTriggered);
            result.setDetections(convertDetections(detections, frame.width(), frame.height()));

            return result;

        } catch (Exception e) {
            log.error("Error during YOLO processing", e);
            return null;
        }
    }


    // ====================== UTILITIES ====================== //

    private Mat base64ToMat(String raw) {
        try {
            String base64 = raw.contains(",") ? raw.split(",")[1] : raw;
            byte[] decoded = Base64.getDecoder().decode(base64);

            return Imgcodecs.imdecode(new MatOfByte(decoded), Imgcodecs.IMREAD_COLOR);

        } catch (Exception e) {
            log.error("⚠ Failed to decode base64 frame", e);
            return null;
        }
    }


    private Image matToDjlImage(Mat mat) {
        Mat rgb = new Mat();
        Imgproc.cvtColor(mat, rgb, Imgproc.COLOR_BGR2RGB);

        int w = rgb.width();
        int h = rgb.height();
        int channels = rgb.channels();

        byte[] raw = new byte[w * h * channels];
        rgb.get(0, 0, raw);

        int[] intPixels = new int[w * h];

        for (int i = 0; i < h; i++) {
            for (int j = 0; j < w; j++) {
                int idx = (i * w + j) * channels;

                int r = raw[idx] & 0xFF;
                int g = raw[idx + 1] & 0xFF;
                int b = raw[idx + 2] & 0xFF;

                intPixels[i * w + j] = (r << 16) | (g << 8) | b;
            }
        }

        return ImageFactory.getInstance().fromPixels(intPixels, w, h);
    }

    private Mat drawDetections(Mat frame, DetectedObjects detections) {
        Mat output = frame.clone();

        for (int i =0;i<detections.items().size();i++) {
            DetectedObject obj = detections.item(i);
            if (obj.getProbability() < confidenceThreshold) continue;

            Rectangle rect = obj.getBoundingBox().getBounds();

            int x = (int) (rect.getX() * frame.width());
            int y = (int) (rect.getY() * frame.height());
            int w = (int) (rect.getWidth() * frame.width());
            int h = (int) (rect.getHeight() * frame.height());

            Imgproc.rectangle(
                    output,
                    new Point(x, y),
                    new Point(x + w, y + h),
                    new Scalar(0, 255, 0),
                    2
            );

            Imgproc.putText(
                    output,
                    obj.getClassName() + " " + String.format("%.2f", obj.getProbability()),
                    new Point(x, Math.max(y - 10, 20)),
                    Imgproc.FONT_HERSHEY_SIMPLEX,
                    0.6,
                    new Scalar(0, 255, 0),
                    2
            );
        }

        return output;
    }

    private String matToBase64(Mat mat) {
        MatOfByte mob = new MatOfByte();
        Imgcodecs.imencode(".jpg", mat, mob);
        return Base64.getEncoder().encodeToString(mob.toArray());
    }


    private boolean checkForAlerts(DetectedObjects detections) {
        return detections.items().stream().anyMatch(obj -> obj.getProbability() >= confidenceThreshold &&
                alertObjects.contains(obj.getClassName().toLowerCase()));
    }


    private List<com.objecttracking.dto.Detection> convertDetections(
            DetectedObjects detections,
            int frameW,
            int frameH
    ) {

        List<com.objecttracking.dto.Detection> list = new ArrayList<>();

        for (int i =0;i<detections.items().size();i++) {
            DetectedObject obj = detections.item(i);

            if (obj.getProbability() < confidenceThreshold) continue;

            ai.djl.modality.cv.output.Rectangle rect = obj.getBoundingBox().getBounds();

            com.objecttracking.dto.BoundingBox box =
                    new com.objecttracking.dto.BoundingBox(
                            (int) (rect.getX() * frameW),
                            (int) (rect.getY() * frameH),
                            (int) (rect.getWidth() * frameW),
                            (int) (rect.getHeight() * frameH)
                    );

            list.add(new com.objecttracking.dto.Detection(
                    obj.getClassName(),
                    obj.getProbability(),
                    box
            ));
        }

        return list;
    }


    // ====================== SETTINGS ====================== //

    public void setConfidenceThreshold(double threshold) {
        this.confidenceThreshold = threshold;
    }

    public void setAlertObjects(Set<String> objects) {
        alertObjects.clear();
        alertObjects.addAll(objects);
    }


    @PreDestroy
    public void shutdown() {
        if (predictor != null) predictor.close();
        if (model != null) model.close();
    }
}