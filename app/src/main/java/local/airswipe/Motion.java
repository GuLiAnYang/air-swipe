package local.airswipe;

/** Coordinates are upright, normalized to the image, with positive y downwards. */
final class Motion {
    enum Result { NONE, NEXT, PREVIOUS }
    private final float threshold;
    private float x0, y0, lastY;
    private long start = -1, last = -1, cooldown;
    private boolean ready;
    private int steps, stableFrames;
    private int progress;
    int progress() { return progress; }
    // A missing detection cannot count as motion. Keep a recently armed trajectory only.
    Result missing(long t) {
        progress = 0;
        if (!ready || t <= last || t - last > 220) reset();
        return Result.NONE;
    }

    Motion(float threshold) { this.threshold = threshold; }
    boolean nearOrigin(float x, float y) {
        return Math.abs(y-y0) <= threshold*.6f && Math.abs(x-x0) <= .14f;
    }
    boolean ready() { return ready; }
    void accepted(long now) {
        cooldown = now + Gestures.COOLDOWN_MS;
        reset();
    }
    void resetSession() { reset(); cooldown = 0; last = -1; }
    void reset() { progress = 0; start = -1; ready = false; steps = 0; }
    private void anchor(long t, float x, float y) {
        start = t;
        stableFrames = 0;
        x0 = x;
        y0 = lastY = y;
        ready = false;
        steps = 0;
    }
    Result sample(long t, float x, float y, boolean track) {
        progress = 0;
        if (!track || !Float.isFinite(x) || !Float.isFinite(y) || t < cooldown) {
            reset();
            return Result.NONE;
        }
        if (start < 0 || t - last > 240 || t <= last) anchor(t, x, y);
        last = t;
        float dx = Math.abs(x - x0), dy = y - y0;
        if (!ready) {
            if (dx > .055f || Math.abs(dy) > .04f) anchor(t, x, y);
            if (Gestures.stable(t - start, ++stableFrames)) { ready = true; start = t; }
            return Result.NONE;
        }
        if (dx > .18f || Math.abs(y - lastY) > .32f) {
            anchor(t, x, y);
            return Result.NONE;
        }
        lastY = y;
        progress = Math.round(100 * dy / threshold);
        if (Math.abs(dy) < .035f) { start = t; steps = 0; }
        else steps++;
        if (t - start > 720) {
            anchor(t, x, y);
        } else if (steps >= 2 && Math.abs(dy) >= threshold && Math.abs(dy) > dx * 1.12f) {
            accepted(t);
            return dy < 0 ? Result.NEXT : Result.PREVIOUS;
        }
        return Result.NONE;
    }
}
