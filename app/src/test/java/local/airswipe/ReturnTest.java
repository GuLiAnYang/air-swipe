package local.airswipe;

import org.junit.Test;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;

public class ReturnTest {
    private final Gestures g = new Gestures(.11f);

    private Motion.Result frame(int t, float x, float y, float tilt) {
        FingerPose p = new FingerPose();
        p.read(FingerPoseTest.pose(1, tilt));
        return g.sample(t,x,y,p);
    }
    private void start(boolean finger, int sign) {
        g.reset();
        for (int t=0;t<=120;t+=60) assertEquals(NONE,frame(t,.5f,.5f,0));
        float tilt=finger ? sign*.8f : 0;
        assertEquals(NONE,frame(180,.5f,finger?.5f:.5f+sign*.07f,tilt));
        assertEquals(sign<0?NEXT:PREVIOUS,frame(240,.5f,finger?.5f:.5f+sign*.16f,tilt));
    }
    @Test public void palmCanReturnPartwayAndRepeatWithoutLeavingView() {
        for (int sign:new int[]{-1,1}) {
            start(false,sign);
            float center=.5f+sign*.09f;
            for(int t=300;t<=960;t+=60) assertEquals(NONE,frame(t,.67f,center,0));
            assertTrue(g.motion.ready());
            assertEquals(NONE,frame(1020,.67f,center+sign*.06f,0));
            assertEquals(sign<0?NEXT:PREVIOUS,frame(1080,.67f,center+sign*.15f,0));
        }
    }
    @Test public void fingerCanRelaxAtDifferentAngleAndRepeat() {
        for(int sign:new int[]{-1,1}) {
            start(true,sign);
            for(int t=300;t<=960;t+=60) assertEquals(NONE,frame(t,.5f,.5f,sign*.27f));
            assertTrue(g.fingers.ready());
            assertEquals(NONE,frame(1020,.5f,.5f,sign*.85f));
            assertEquals(sign<0?NEXT:PREVIOUS,frame(1080,.5f,.5f,sign*.85f));
        }
    }
    @Test public void overshootThenPartialReturnAllowsSwitchToFinger() {
        start(false,-1);
        assertEquals(NONE,frame(300,.5f,.22f,0));
        for(int t=360;t<=960;t+=60) assertEquals(NONE,frame(t,.5f,.33f,0));
        assertTrue(g.fingers.ready());
        assertEquals(NONE,frame(1020,.5f,.33f,-.75f));
        assertEquals(NEXT,frame(1080,.5f,.33f,-.75f));
    }
    @Test public void endpointJitterDoesNotUnlock() {
        for(boolean finger:new boolean[]{true,false}) {
            start(finger,-1);
            for(int t=300;t<=1800;t+=60) {
                float noise=t%120==0?.01f:-.01f;
                assertEquals(NONE,frame(t,.5f,finger?.5f:.34f+noise,finger?-.8f+noise:0));
                assertTrue(g.returning());
            }
        }
    }
    @Test public void tenConsecutiveSwipesWithoutMissingFrames() {
        for(boolean finger:new boolean[]{true,false}) {
            g.reset();
            for(int t=0;t<=120;t+=60) assertEquals(NONE,frame(t,.5f,.5f,0));
            for(int n=0;n<10;n++) {
                int t=120+n*720;
                int sign=n%2==0 ? -1 : 1;
                float tilt=finger?sign*.8f:0;
                assertEquals(NONE,frame(t+60,.5f,finger?.5f:.5f+sign*.07f,tilt));
                assertEquals(sign<0?NEXT:PREVIOUS,frame(t+120,.5f,finger?.5f:.5f+sign*.16f,tilt));
                for(int dt=180;dt<=720;dt+=60) {
                    assertEquals(NONE,frame(t+dt,.5f,.5f,0));
                    assertEquals(dt==720,g.motion.ready());
                    assertEquals(dt==720,g.fingers.ready());
                }
            }
        }
    }
    @Test public void groupReleaseWithOneOccludedFinger() {
        for(int t=0;t<=120;t+=60) frame(t,.5f,.5f,0);
        FingerPose p=new FingerPose();
        p.read(FingerPoseTest.pose(15,-.8f));
        assertEquals(NONE,g.sample(180,.5f,.5f,p));
        assertEquals(NEXT,g.sample(240,.5f,.5f,p));
        p.read(FingerPoseTest.pose(1,-.9f));
        for(int t=300;t<=840;t+=60) assertEquals(NONE,g.sample(t,.5f,.5f,p));
        assertTrue(g.motion.ready() && g.fingers.ready());
    }
}
