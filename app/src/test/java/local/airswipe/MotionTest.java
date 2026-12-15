package local.airswipe;

import org.junit.Test;
import static local.airswipe.Motion.Result.*;
import static org.junit.Assert.*;

public class MotionTest {
    private final Motion m = new Motion(.16f);
    private void hold(long start) {
        for (int i = 0; i <= 240; i += 80)
            assertEquals(NONE, m.sample(start + i,.5f,.5f,true));
        assertTrue(m.ready());
    }
    private Motion.Result move(long start, int sign) {
        assertEquals(NONE, m.sample(start + 80,.5f,.5f + sign * .08f,true));
        return m.sample(start + 160,.5f,.5f + sign * .18f,true);
    }
    @Test public void practiceKeepsResultAndCounts() {
        PracticeFeedback f = new PracticeFeedback();
        f.accept(NEXT);
        f.accept(NONE);
        assertEquals("↑  上挥 · 下一条",f.result());
        f.accept(PREVIOUS);
        f.accept(PREVIOUS);
        assertEquals("↓  下挥 · 上一条",f.result());
        assertEquals(1,f.up);
        assertEquals(2,f.down);
        assertEquals(0,new PracticeFeedback().up);
    }
    @Test public void practiceHints() {
        assertTrue(PracticeFeedback.hint(false,false,false,false).startsWith("未看到手"));
        assertTrue(PracticeFeedback.hint(true,false,false,false).contains("垂直朝向屏幕"));
        assertTrue(PracticeFeedback.hint(true,true,false,false).contains("停稳"));
        assertTrue(PracticeFeedback.hint(true,true,true,true).contains("已就绪"));
    }
    @Test public void shortDropDuringSwipe() {
        hold(0);
        assertEquals(NONE,m.sample(320,.5f,.43f,true));
        assertEquals(NONE,m.missing(400));
        assertEquals(NEXT,m.sample(480,.5f,.31f,true));
    }
    @Test public void shortDropDown() {
        hold(0);
        assertEquals(NONE,m.sample(320,.5f,.57f,true));
        assertEquals(NONE,m.missing(400));
        assertEquals(PREVIOUS,m.sample(480,.5f,.69f,true));
    }
    @Test public void disappearanceIsNotMovement() {
        hold(0);
        m.sample(320,.5f,.43f,true);
        for (int t=400;t<800;t+=80) assertEquals(NONE,m.missing(t));
        assertFalse(m.ready());
        assertEquals(NONE,m.sample(800,.5f,.31f,true));
    }
    @Test public void moderateMotionAtDefault() {
        Motion standard = new Motion(.11f);
        for (int t=0;t<=240;t+=80) standard.sample(t,.5f,.5f,true);
        assertEquals(NONE,standard.sample(320,.5f,.445f,true));
        assertEquals(-61,standard.progress());
        assertEquals(NEXT,standard.sample(400,.5f,.38f,true));
    }
    @Test public void practiceMeterOnlyCompletesOnHit() {
        PracticeFeedback f = new PracticeFeedback();
        f.track(100,120,NONE);
        assertTrue(f.distance().endsWith("99%"));
        f.track(180,140,PREVIOUS);
        assertTrue(f.distance().endsWith("100%"));
        f.track(1400,0,NONE);
        assertTrue(f.distance().endsWith("  0%"));
    }
    @Test public void upNext() { hold(0); assertEquals(NEXT, move(240,-1)); }
    @Test public void downPrevious() { hold(0); assertEquals(PREVIOUS, move(240,1)); }
    @Test public void noHold() { assertEquals(NONE, move(0,-1)); }
    @Test public void noPalm() {
        hold(0);
        assertEquals(NONE,m.sample(320,.5f,.42f,false));
        assertEquals(NONE,m.sample(400,.5f,.30f,true));
    }
    @Test public void lostFrames() { hold(0); assertEquals(NONE,move(600,-1)); }
    @Test public void rebound() {
        hold(0);
        assertEquals(NEXT,move(240,-1));
        for (int t=480;t<=800;t+=80) assertEquals(NONE,m.sample(t,.5f,.5f,true));
        assertEquals(NONE,move(800,1));
        assertFalse(m.ready());
        hold(1600);
        assertEquals(PREVIOUS,move(1840,1));
    }
    @Test public void horizontal() {
        hold(0);
        assertEquals(NONE,m.sample(320,.6f,.42f,true));
        assertEquals(NONE,m.sample(400,.73f,.32f,true));
    }
    @Test public void jitter() {
        hold(0);
        for(int i=1;i<35;i++)
            assertEquals(NONE,m.sample(240+80*i,.5f,.5f + .02f*(i%3-1),true));
    }
    @Test public void slowDrift() {
        hold(0);
        for (int i=1;i<16;i++) assertEquals(NONE,m.sample(240+i*100,.5f,.5f+i*.014f,true));
    }
    @Test public void standbyTransitions() {
        assertNull(Targets.DEFAULT.eligible("launcher",true,true));
        assertEquals(Targets.DOUYIN,Targets.DEFAULT.eligible(Targets.DOUYIN,true,true));
        assertNull(Targets.DEFAULT.eligible(null,true,true));
        assertEquals(Targets.HONGGUO,Targets.DEFAULT.eligible(Targets.HONGGUO,true,true));
        assertNull(Targets.DEFAULT.eligible(Targets.HONGGUO,false,true));
        assertNull(Targets.DEFAULT.eligible(Targets.AUTO,true,true));
    }
    @Test public void noWrongWindow() {
        for (String target : new String[]{Targets.DOUYIN,Targets.HONGGUO}) {
            assertTrue(Targets.DEFAULT.allow(target,target,true,true));
            assertFalse(Targets.DEFAULT.allow(target,target,false,true));
            assertFalse(Targets.DEFAULT.allow(target,target,true,false));
            assertFalse(Targets.DEFAULT.allow(target,null,true,true));
            assertFalse(Targets.DEFAULT.allow(target,"other",true,true));
        }
        assertFalse(Targets.DEFAULT.allow(Targets.DOUYIN,Targets.HONGGUO,true,true));
        assertFalse(Targets.DEFAULT.allow(Targets.PRACTICE,Targets.PRACTICE,true,true));
        assertFalse(Targets.DEFAULT.allow("other","other",true,true));
    }
}
