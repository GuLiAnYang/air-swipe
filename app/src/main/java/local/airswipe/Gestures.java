package local.airswipe;

import static local.airswipe.Motion.Result.*;

/** Shares the same camera-facing neutral pose between finger and palm gestures. */
final class Gestures {
    static final int SETTLE_MS = 60;
    static final int MIN_STABLE_FRAMES = 3;
    static final int COOLDOWN_MS = 600;
    static boolean stable(long elapsed, int frames) {
        return elapsed >= SETTLE_MS && frames >= MIN_STABLE_FRAMES;
    }
    final Motion motion;
    final FingerGesture fingers;
    boolean palm, seen, fingerHit;
    private long centeredAt = -1, lastSeen = -1;
    private boolean returning, findingNeutral;

    Gestures(float distance) {
        motion = new Motion(distance);
        fingers = new FingerGesture(distance);
    }
    void reset() {
        motion.resetSession();
        fingers.reset();
        centeredAt = lastSeen = -1;
        palm = seen = fingerHit = returning = false;
    }
    // Sample faster only while finding neutral. Keep idle and armed rates unchanged.
    int frameIntervalMs() {
        if (motion.ready() || fingers.ready()) return 38;
        return seen && findingNeutral && !returning() ? 28 : 65;
    }
    boolean returning() { return returning || fingers.held(); }

    Motion.Result missing(long now) {
        seen = palm = fingerHit = false;
        fingers.missing();
        if (now-lastSeen > 240) {
            centeredAt = -1;
            returning = false;
            fingers.clear();
        }
        return motion.missing(now);
    }

    Motion.Result sample(long now, float x, float y, FingerPose pose) {
        seen = true;
        fingerHit = false;
        if (now-lastSeen>240) returning=false;
        lastSeen=now;
        // Ignore the thumb and tolerate a single occluded finger.
        findingNeutral = pose.neutral != 0;
        palm = Integer.bitCount(pose.neutral)>=3;
        if (palm) centeredAt = now;
        if (returning) {
            if (!motion.returned(y) || !palm) return NONE;
            returning=false;
        }
        // Require neutral to arm, but the fingertips can rotate during the stroke.
        boolean track = palm || (motion.ready() && centeredAt>=0 && now-centeredAt<=650);
        Motion.Result swipe = motion.sample(now,x,y,track && !fingers.held());
        if (swipe != NONE) {
            fingers.palmAccepted(now);
            returning=true;
            return swipe;
        }
        Motion.Result finger = fingers.sample(now,x,y,pose);
        if (finger != NONE) {
            fingerHit = true;
            motion.accepted(now);
        }
        return finger;
    }
}
