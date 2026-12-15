package local.airswipe;

import org.junit.Test;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;

public class TimingTest {
    final Gestures g=new Gestures(.11f);
    Motion.Result sample(int time, float y, float tilt) {
        FingerPose pose=new FingerPose();
        pose.read(FingerPoseTest.pose(1,tilt));
        return g.sample(time,.5f,y,pose);
    }
    void neutral(int t) { assertEquals(NONE,sample(t,.5f,0)); }
    void both(boolean ready) {
        assertEquals(ready,g.motion.ready());
        assertEquals(ready,g.fingers.ready());
    }
    @Test public void stableAt60ButNot59() {
        neutral(0); neutral(30); neutral(59); both(false);
        neutral(60); both(true);
    }
    @Test public void twoFramesNeverSuffice() {
        neutral(0); neutral(160); both(false);
        neutral(230); both(true);
    }
    @Test public void moveBeforeSettlingRestartsTimer() {
        neutral(0); neutral(60);
        assertEquals(NONE,sample(120,.60f,0)); both(false);
        assertEquals(NONE,sample(180,.60f,0)); both(false);
        assertEquals(NONE,sample(240,.60f,0)); both(true);
    }
    @Test public void bothModesReadyAgainAfterReturn() {
        for (boolean finger:new boolean[]{false,true}) {
            g.reset();
            neutral(0); neutral(60); neutral(120); both(true);
            assertEquals(NONE,sample(180,finger?.5f:.43f,finger?-.8f:0));
            assertEquals(NEXT,sample(240,finger?.5f:.36f,finger?-.8f:0));
            for(int t=300;t<840;t+=60) {neutral(t); both(false);}
            neutral(840); both(true); neutral(900); both(true);
            neutral(960); both(true);
            assertEquals(NONE,sample(1020,finger?.5f:.57f,finger?.8f:0));
            assertEquals(PREVIOUS,sample(1080,finger?.5f:.64f,finger?.8f:0));
        }
    }
    @Test public void noReturnNoRepeatAfterCooldown() {
        neutral(0); neutral(60); neutral(120);
        assertEquals(NONE,sample(180,.5f,-.8f));
        assertEquals(NEXT,sample(240,.5f,-.8f));
        for(int t=300;t<2000;t+=60) {
            assertEquals(NONE,sample(t,.5f,-.8f));
            both(false);
        }
    }
}
