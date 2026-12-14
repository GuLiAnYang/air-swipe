package local.airswipe;

import java.util.Arrays;
import static local.airswipe.Motion.Result.*;

/** Each non-thumb finger independently learns a stable half-bent neutral.
 * A gesture consumes all candidates, including simultaneous finger movements. */
final class FingerGesture {
    private final float[] zero = new float[4];
    private final long[] since = new long[4];
    private final int[] stableFrames = new int[4];
    private final float threshold;
    private int armed, pending, locked;
    private long last, first, cooldown, released;
    private float x0,y0;
    private int progress;
    FingerGesture(float distance) {
        threshold = distance < .09f ? .30f : distance > .14f ? .52f : .40f;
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
        last=now;
        progress=0;
        if (held()) {
            int back = 0;
            for(int i=0;i<4;i++)
                if (Math.abs(pose.slope[i]-zero[i]) < .22f) back |= 1<<i;
            if ((back & pose.neutral & locked) != locked) released=-1;
            else if (released<0) released=now;
            else if (now-released>=100) locked=0;
            return NONE;
        }
        if (now < cooldown) return NONE;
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
                } else if (Gestures.stable(now-since[i],++stableFrames[i])) armed|=bit;
                continue;
            }
            if (!Float.isFinite(value)) {
                armed &= ~bit;
                since[i]=-1;
                continue;
            }
            float delta=value-zero[i];
            int percent=Math.round(100*delta/threshold);
            if (Math.abs(percent)>Math.abs(progress)) progress=percent;
            if (delta<=-threshold) up|=bit;
            if (delta>=threshold) down|=bit;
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
        locked=up|down;
        released=-1;
        cooldown=now+Gestures.COOLDOWN_MS;
        clear();
        return up!=0 ? NEXT : PREVIOUS;
    }
}
