package local.airswipe;
import org.junit.Test;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;
public class FingerGestureTest {
    private final FingerGesture f=new FingerGesture(.11f);
    Motion.Result frame(long t,int mask,float angle) {
        FingerPose pose=new FingerPose();
        pose.read(FingerPoseTest.pose(mask,angle));
        return f.sample(t,.5f,.5f,pose);
    }
    void arm() {
        f.reset();
        for(int t=0;t<=240;t+=80) assertEquals(NONE,frame(t,0,0));
        assertTrue(f.ready());
    }
    @Test public void eachFingerAndGroupsBothDirectionsAndReturn() {
        for(int mask=1;mask<=15;mask++) for(int sign:new int[]{1,-1}) {
            arm();
            assertEquals(NONE,frame(320,mask,.7f*sign));
            assertEquals(sign>0?PREVIOUS:NEXT,frame(400,mask,.7f*sign));
            for(int t=480;t<=1680;t+=80) assertEquals(NONE,frame(t,mask,.7f*sign));
            assertTrue(f.held());
            for(int t=1760;t<=2240;t+=80) assertEquals(NONE,frame(t,0,0));
            assertTrue(f.ready());
            assertEquals(NONE,frame(2320,mask,-.7f*sign));
            assertEquals(sign>0?NEXT:PREVIOUS,frame(2400,mask,-.7f*sign));
        }
    }
    @Test public void noParallelStartOrStalePose() {
        for(int t=0;t<=480;t+=80) assertEquals(NONE,frame(t,15,-.9f));
        assertFalse(f.ready());
        arm();
        assertEquals(NONE,frame(320,1,.7f));
        assertEquals(NONE,frame(800,1,.7f));
        f.reset();
        assertEquals(NONE,frame(880,1,.7f));
    }
    @Test public void oneFrameNoiseAndJitter() {
        arm();
        assertEquals(NONE,frame(320,1,-.7f));
        for(int t=400;t<=1600;t+=80) assertEquals(NONE,frame(t,15,.12f));
    }
    @Test public void palmTravelCancelsFinger() {
        arm();
        frame(320,1,.8f);
        FingerPose p=new FingerPose();
        p.read(FingerPoseTest.pose(1,.8f));
        assertEquals(NONE,f.sample(400,.5f,.62f,p));
        f.palmAccepted(480);
        for(int t=560;t<=1040;t+=80) assertEquals(NONE,frame(t,0,0));
        assertFalse(f.ready());
    }
    @Test public void oppositeFingersDoNotTrigger() {
        arm();
        FingerPose p=new FingerPose();
        float[] points=FingerPoseTest.pose(3,.75f);
        points[25]*=-1;
        p.read(points);
        assertEquals(NONE,f.sample(320,.5f,.5f,p));
        assertEquals(NONE,f.sample(400,.5f,.5f,p));
    }
    @Test public void countSeparatelyAndShareCooldown() {
        PracticeFeedback feedback=new PracticeFeedback();
        feedback.accept(NEXT,true);
        assertEquals("↑ 手指上挥 · 下一条",feedback.result());
        feedback.accept(PREVIOUS,true);
        assertEquals("↓ 手指下挥 · 上一条",feedback.result());
        assertEquals(1,feedback.fingerUp);
        assertEquals(1,feedback.fingerDown);
        assertEquals(2,feedback.total());
        assertEquals(0,feedback.up+feedback.down);
        Motion m=new Motion(.1f);
        m.accepted(0);
        for (int t=80;t<600;t+=80) {
            assertEquals(NONE,m.sample(t,.5f,.5f,true));
            assertFalse(m.ready());
        }
    }
}
