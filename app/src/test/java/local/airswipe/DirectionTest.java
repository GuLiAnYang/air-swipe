package local.airswipe;

import org.junit.Test;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;

public class DirectionTest {
    private Gestures g;
    private Motion.Result frame(int t,float y,float angle) {
        FingerPose p=new FingerPose();
        p.read(FingerPoseTest.pose(1,angle));
        return g.sample(t,.5f,y,p);
    }
    private void arm(float level) {
        g=new Gestures(level);
        for(int t=0;t<=240;t+=60) assertEquals(NONE,frame(t,.5f,0));
        assertTrue(g.motion.ready() && g.fingers.ready());
    }
    @Test public void lighterUpForBothModes() {
        arm(.11f);
        assertEquals(NONE,frame(300,.46f,0));
        assertEquals(NEXT,frame(360,.405f,0));
        arm(.11f);
        assertEquals(NONE,frame(300,.5f,-.36f));
        assertEquals(NEXT,frame(360,.5f,-.36f));
    }
    @Test public void relaxedHandDoesNotGoBack() {
        arm(.11f);
        assertEquals(NONE,frame(300,.56f,0));
        assertEquals(NONE,frame(360,.62f,0));
        assertEquals(PREVIOUS,frame(420,.65f,0));
        arm(.11f);
        assertEquals(NONE,frame(300,.5f,.45f));
        assertEquals(NONE,frame(360,.5f,.45f));
        assertEquals(NONE,frame(420,.5f,.63f));
        assertEquals(PREVIOUS,frame(480,.5f,.65f));
    }
    @Test public void suddenPositionShiftThenStationary() {
        for(int sign:new int[]{-1,1}) {
            arm(.11f);
            for(int t=300;t<=1200;t+=60) assertEquals(NONE,frame(t,.5f+sign*.16f,0));
        }
    }
    @Test public void reversingNoiseIsNotTravel() {
        arm(.11f);
        assertEquals(NONE,frame(300,.56f,0));
        assertEquals(NONE,frame(360,.36f,0));
        assertEquals(NONE,frame(420,.36f,0));
    }
    @Test public void slowFingerDriftInEitherDirection() {
        for(int sign:new int[]{-1,1}) {
            arm(.11f);
            for(int i=1;i<=36;i++) assertEquals(NONE,frame(240+60*i,.5f,sign*i*.02f));
        }
    }
    @Test public void missingFrameCannotConfirmFingerSpike() {
        arm(.11f);
        assertEquals(NONE,frame(300,.5f,.7f));
        g.missing(360);
        assertEquals(NONE,frame(420,.5f,.7f));
        assertEquals(NONE,frame(480,.5f,0));
    }
    @Test public void gradualPalmDriftAtAllLevels() {
        for(float level:new float[]{.075f,.11f,.16f}) for(int sign:new int[]{-1,1}) {
            arm(level);
            for(int i=1;i<=25;i++) assertEquals(NONE,frame(240+i*80,.5f+sign*i*.012f,0));
        }
    }
    @Test public void relaxingTiltToCenterIsNotAnUpStroke() {
        g=new Gestures(.11f);
        for(int t=0;t<=240;t+=60) assertEquals(NONE,frame(t,.5f,.41f));
        assertEquals(NONE,frame(300,.5f,.02f));
        assertEquals(NONE,frame(360,.5f,0));
    }
    @Test public void fastUpWithFollowThroughCountsButAJitterDoesNot() {
        for(float end:new float[]{.385f,.35f}) {
            arm(.11f);
            assertEquals(NONE,frame(300,.40f,0));
            assertEquals(end<.38f?NEXT:NONE,frame(360,end,0));
        }
    }
    @Test public void neutralSamplingIsBriefAndKeepsThreeFrames() {
        g=new Gestures(.11f);
        assertEquals(65,g.frameIntervalMs());
        frame(0,.5f,0);
        assertEquals(28,g.frameIntervalMs());
        frame(33,.5f,0);
        assertFalse(g.motion.ready() || g.fingers.ready());
        frame(66,.5f,0);
        assertTrue(g.motion.ready() && g.fingers.ready());
        assertEquals(38,g.frameIntervalMs());
        g.missing(400);
        assertEquals(65,g.frameIntervalMs());
    }
}
