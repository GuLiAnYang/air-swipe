package local.airswipe;

import java.util.Arrays;
import static local.airswipe.Motion.Result.*;

/** Each non-thumb finger independently learns a stable half-bent neutral.
 * A gesture consumes all candidates, including simultaneous finger movements. */
final class FingerGesture {
    private final float[] zero = new float[4];
    private final float[] peakTravel = new float[4];
    private int direction;
    private final long[] since = new long[4];
    private final int[] stableFrames = new int[4];
    private final long[] neutralAt = new long[4];
    private final float upLimit, downLimit;
    private int armed, pending, locked;
    private long last, first, cooldown, released;
    private float x0,y0;
    private int progress;
    FingerGesture(float distance) {
        upLimit = distance < .09f ? .26f : distance > .14f ? .44f : .34f;
        downLimit = distance < .09f ? .40f : distance > .14f ? .62f : .52f;
        reset();
    }
    void reset() {
        clear();
        last = -1;
        locked = 0;
        cooldown = 0;
        released = -1;
    }
    void clear() {
        Arrays.fill(since,-1);
        pending = armed = progress = 0;
    }
    void missing() {
        clear();
        released=-1;
    }
    void palmAccepted(long now) {
        reset();
        cooldown = now + Gestures.COOLDOWN_MS;
    }
    boolean ready() { return armed != 0; }
    boolean held() { return locked != 0; }
    int progress() { return progress; }
    Motion.Result sample(long now,float x,float y,FingerPose pose) {
        if (last < 0 || now <= last || now-last > 240) {
            clear();
            locked = 0;
            x0=x; y0=y;
        }
        if (now-last > 150) pending=0;
        last=now;
        progress=0;
        if (held()) {
            // Compare against this stroke's furthest excursion, not an exact old angle.
            int back = 0;
            for (int i=0;i<4;i++) {
                int bit=1<<i;
                if ((locked & bit)==0 || !Float.isFinite(pose.slope[i])) continue;
                float travel=(pose.slope[i]-zero[i])*direction;
                peakTravel[i]=Math.max(peakTravel[i],travel);
                if ((pose.neutral & bit)!=0 && peakTravel[i]-travel>=Math.max(.16f,peakTravel[i]*.4f))
                    back |= bit;
            }
            // A group flick can finish with one finger occluded.
            int required=Math.min(3,Integer.bitCount(locked));
            if (Integer.bitCount(back)<required) released=-1;
            else if (released<0) released=now;
            else if (now-released>=Gestures.SETTLE_MS) locked=0;
            if (held()) return NONE;
            x0=x;
            y0=y;
        }
        if (Math.abs(x-x0)>.08f || Math.abs(y-y0)>.055f) {
            clear();
            // Count this frame as the first sample at the new origin, like Motion.
            x0=x; y0=y;
        }
        int up=0, down=0;
        for(int i=0;i<4;i++) {
            int bit=1<<i;
            float value=pose.slope[i];
            if ((armed & bit)==0) {
                if ((pose.neutral & bit)==0) since[i]=-1;
                else if (since[i]<0 || Math.abs(value-zero[i])>.16f) {
                    since[i]=now;
                    zero[i]=value;
                    stableFrames[i]=1;
                } else if (Gestures.stable(now-since[i],++stableFrames[i]) && now>=cooldown) {
                    armed|=bit;
                    neutralAt[i]=now;
                    zero[i]=value;
                }
                continue;
            }
            if (!Float.isFinite(value)) {
                armed &= ~bit;
                since[i]=-1;
                continue;
            }
            float delta=value-zero[i];
            // A finger must leave neutral and reach the threshold in one short stroke.
            if (Math.abs(delta)<.11f) neutralAt[i]=now;
            int candidates=bit | (bit<<4);
            if (now-neutralAt[i]>320 && (pending & candidates)==0) {
                armed &= ~bit;
                since[i]=-1;
                continue;
            }
            float limit=delta<0 ? upLimit : downLimit;
            int percent=Math.round(100*delta/limit);
            if (Math.abs(percent)>Math.abs(progress)) progress=percent;
            // Relaxing a tilted finger back to level must not count as a flick.
            if (delta<=-upLimit && value<=-.12f) up|=bit;
            if (delta>=downLimit && value>=.12f) down|=bit;
        }
        if (up!=0 && down!=0) { clear(); return NONE; }
        int candidate=up | (down<<4);
        if (candidate==0) { pending=0; return NONE; }
        if ((pending & candidate)==0) {
            pending=candidate;
            first=now;
            return NONE;
        }
        pending &= candidate;
        if (now-first<45) return NONE;
        // Only fingers confirmed across frames participate in the return lock.
        locked=(pending | (pending>>4)) & 15;
        direction=up!=0 ? -1 : 1;
        for (int i=0;i<4;i++) peakTravel[i]=(pose.slope[i]-zero[i])*direction;
        released=-1;
        cooldown=now+Gestures.COOLDOWN_MS;
        clear();
        return up!=0 ? NEXT : PREVIOUS;
    }
}
