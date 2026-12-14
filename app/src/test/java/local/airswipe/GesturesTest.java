package local.airswipe;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;
import org.junit.Test;

public class GesturesTest {
    final Gestures g=new Gestures(.11f);
    Motion.Result frame(int t,float y,int mask,float tilt) {
        FingerPose p=new FingerPose();
        p.read(FingerPoseTest.pose(mask,tilt));
        return g.sample(t,.5f,y,p);
    }
    void hold(int start,int mask,float tilt) {
        for(int t=start;t<=start+240;t+=80) assertEquals(NONE,frame(t,.5f,mask,tilt));
    }
    @Test public void uprightParallelCannotArmPalm() {
        for(int sign:new int[]{-1,1}) {
            g.reset();
            hold(0,15,sign);
            assertFalse(g.motion.ready());
            assertFalse(g.fingers.ready());
            assertEquals(NONE,frame(320,.43f,15,sign));
            assertEquals(NONE,frame(400,.36f,15,sign));
        }
    }
    @Test public void sameNeutralBothDirectionsAndSlowReturn() {
        for (int sign:new int[]{-1,1}) {
            g.reset();
            hold(0,0,0);
            assertTrue(g.motion.ready() && g.fingers.ready());
            assertEquals(NONE,frame(320,.5f+sign*.06f,0,0));
            assertEquals(sign<0 ? NEXT : PREVIOUS,frame(400,.5f+sign*.14f,0,0));
            assertFalse(g.fingerHit);
            for(int t=480;t<2400;t+=80) assertEquals(NONE,frame(t,.5f+sign*.14f,0,0));
            assertTrue(g.returning());
            assertEquals(NONE,frame(2400,.5f+sign*.075f,0,0));
            assertEquals(NONE,frame(2480,.5f,0,0));
            hold(2560,0,0);
            assertTrue(g.motion.ready());
            assertEquals(NONE,frame(2880,.5f-sign*.06f,0,0));
            assertEquals(sign<0 ? PREVIOUS : NEXT,frame(2960,.5f-sign*.14f,0,0));
        }
    }
    @Test public void palmCanRotateAfterNeutral() {
        hold(0,0,0);
        assertEquals(NONE,frame(320,.43f,15,-.75f));
        assertEquals(NEXT,frame(400,.35f,15,-.85f));
        assertFalse(g.fingerHit);
    }
    @Test public void singleFingerStillUsesNeutral() {
        for(int sign:new int[]{-1,1}) {
            g.reset();
            hold(0,0,0);
            assertEquals(NONE,frame(320,.5f,1,sign*.8f));
            assertEquals(sign<0?NEXT:PREVIOUS,frame(400,.5f,1,sign*.8f));
            assertTrue(g.fingerHit);
            assertFalse(g.motion.ready());
        }
    }
    @Test public void oneOccludedFingerAllowedButNotThree() {
        hold(0,1,1);
        assertTrue(g.motion.ready());
        g.reset();
        hold(0,7,1);
        assertFalse(g.motion.ready());
        assertTrue(g.fingers.ready());
    }
    @Test public void resetAndDrop() {
        hold(0,0,0);
        assertEquals(NONE,frame(320,.43f,0,0));
        assertEquals(NONE,g.missing(400));
        assertEquals(NEXT,frame(480,.36f,0,0));
        g.reset();
        assertFalse(g.returning());
        assertFalse(g.motion.ready());
        assertFalse(g.fingers.ready());
    }
}
