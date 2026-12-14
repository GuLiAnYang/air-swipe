package local.airswipe;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import androidx.camera.core.ImageProxy;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import java.util.List;

/** Owned by the single analysis thread. */
final class HandTracker implements AutoCloseable {
    private final HandLandmarker model;
    final Gestures gestures;
    private final FingerPose pose = new FingerPose();
    private final float[] xyz = new float[63];
    void reset() { gestures.reset(); }
    HandTracker(Context context, float distance) {
        gestures = new Gestures(distance);
        BaseOptions base = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build();
        model = HandLandmarker.createFromOptions(context, HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base).setRunningMode(RunningMode.VIDEO).setNumHands(1)
                .setMinHandDetectionConfidence(.60f).setMinTrackingConfidence(.55f).build());
    }

    Motion.Result read(ImageProxy frame, long now) {
        Matrix m = new Matrix();
        m.postRotate(frame.getImageInfo().getRotationDegrees());
        Bitmap raw = frame.toBitmap();
        Bitmap upright = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, false);
        if (upright != raw) raw.recycle();
        MPImage image = new BitmapImageBuilder(upright).build();
        try {
            var detected = model.detectForVideo(image, now);
            var hands = detected.landmarks();
            if (hands.isEmpty() || detected.worldLandmarks().isEmpty())
                return gestures.missing(now);
            List<NormalizedLandmark> hand = hands.get(0);
            float x = 0, y = 0;
            for (int i : new int[]{0,5,9,13,17}) {
                x += hand.get(i).x();
                y += hand.get(i).y();
            }
            var world = detected.worldLandmarks().get(0);
            for (int i=0; i<21; i++) {
                var point = world.get(i);
                xyz[3*i] = point.x();
                xyz[3*i+1] = point.y();
                xyz[3*i+2] = point.z();
            }
            pose.read(xyz);
            return gestures.sample(now,x/5,y/5,pose);
        } finally {
            image.close();
        }
    }
    public void close() { model.close(); }
}
