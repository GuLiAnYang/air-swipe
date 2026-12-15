package local.airswipe;

/** Coordinates are upright, normalized to the image, with positive y downwards. */
final class Motion {
    enum Result { NONE, NEXT, PREVIOUS }
    private final float threshold;
    private float x0, y0, lastY, departureY, jumpY;
    private long start = -1, last = -1, cooldown;
    private boolean ready;
    private int steps, stableFrames;
    private int direction;
    private int progress;
    int progress() { return progress; }
    // A missing detection cannot count as motion. Keep a recently armed trajectory only.
    Result missing(long t) {
        progress = 0;
        if (!ready || t <= last || t - last > 220) reset();
        return Result.NONE;
    }

    Motion(float threshold) { this.threshold = threshold; }
    private float peakTravel;
    // Track overshoot after acceptance. Horizontal repositioning is harmless:
    // the next stable neutral supplies both coordinates for the new origin.
    boolean returned(float y) {
        if (!Float.isFinite(y)) return false;
        float travel = (y-y0)*direction;
        peakTravel = Math.max(peakTravel, travel);
        return peakTravel-travel >= Math.max(.035f, peakTravel*.38f);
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
        y0 = lastY = departureY = y;
        ready = false;
        steps = 0;
    }
    Result sample(long t, float x, float y, boolean track) {
        progress = 0;
        if (!track || !Float.isFinite(x) || !Float.isFinite(y)) {
            reset();
            return Result.NONE;
        }
        if (start < 0 || t - last > 240 || t <= last) anchor(t, x, y);
        last = t;
        float dx = Math.abs(x - x0), dy = y - y0;
        if (!ready) {
            if (dx > .055f || Math.abs(dy) > .04f) anchor(t, x, y);
            // Collect stable frames during cooldown, never emit or arm early.
            if (Gestures.stable(t - start, ++stableFrames) && t >= cooldown) {
                ready = true;
                start = t;
                x0 = x;
                y0 = lastY = departureY = y;
            }
            return Result.NONE;
        }
        if (dx > .18f || Math.abs(y - lastY) > .32f) {
            anchor(t, x, y);
            return Result.NONE;
        }
        float step = y - lastY;
        lastY = y;
        float limit = dy < 0 ? threshold * .82f : threshold + .02f;
        progress = Math.round(100 * dy / limit);
        int sign = dy < 0 ? -1 : 1;
        // Only real travel counts. A jump followed by a stationary frame is not a stroke.
        if (Math.abs(dy) < .025f) {
            start = t;
            departureY = y;
            steps = 0;
            return Result.NONE;
        }
        if (t - start > 330 || (steps > 0 && sign != direction) || step * sign < -.022f) {
            anchor(t, x, y);
            return Result.NONE;
        }
        if (step * sign < .009f) return Result.NONE;
        // A fast first step may already cross the limit. Require follow-through,
        // so a tracking jump with a little jitter cannot confirm itself.
        if (steps == 0) jumpY = Math.abs(dy) >= limit ? y : Float.NaN;
        else if (Float.isFinite(jumpY) && (y-jumpY)*sign < .025f) return Result.NONE;
        direction = sign;
        steps++;
        // Require 20% of the image height per second, measured outside the dead zone.
        if (steps >= 2 && Math.abs(dy) >= limit && Math.abs(dy) > dx * 1.12f
                && (y - departureY) * sign >= .00020f * (t - start)) {
            peakTravel = Math.abs(dy);
            accepted(t);
            return dy < 0 ? Result.NEXT : Result.PREVIOUS;
        }
        return Result.NONE;
    }
}
