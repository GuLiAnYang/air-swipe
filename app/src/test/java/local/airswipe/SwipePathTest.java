package local.airswipe;

import org.junit.Test;
import static org.junit.Assert.*;
import static local.airswipe.Motion.Result.*;

public class SwipePathTest {
    @Test public void douyinForwardStartsInMiddle() {
        SwipePath s = SwipePath.forApp(Targets.DEFAULT, Targets.DOUYIN,NEXT,1080,2400);
        assertEquals(583,s.x);
        assertEquals(1320,s.start);
        assertEquals(456,s.end);
        assertEquals(150,s.duration);
        assertTrue(s.fits(0,110,1080,2280));
        assertTrue((s.start-s.end)/150f > (1752-696)/260f);
    }
    @Test public void preserveOtherDirections() {
        SwipePath s = SwipePath.forApp(Targets.DEFAULT, Targets.HONGGUO,NEXT,1080,2400);
        assertEquals(1752,s.start);
        assertEquals(696,s.end);
        assertEquals(260,s.duration);
        for(String app : new String[]{Targets.HONGGUO,Targets.DOUYIN}) {
            SwipePath back=SwipePath.forApp(Targets.DEFAULT, app,PREVIOUS,1080,2400);
            assertEquals(s.x,back.x);
            assertEquals(s.start,back.end);
            assertEquals(s.end,back.start);
            assertEquals(s.duration,back.duration);
        }
    }
    @Test public void outsideBoundsRejected() {
        SwipePath s = SwipePath.forApp(Targets.DEFAULT, Targets.DOUYIN,NEXT,1440,3200);
        assertFalse(s.fits(0,s.end+1,1440,3200));
        assertFalse(s.fits(0,0,1440,s.start));
        assertFalse(s.fits(0,0,s.x,3200));
        assertFalse(s.fits(s.x+1,0,1440,3200));
    }
    @Test public void cannotDispatchForUnsupportedInputs() {
        assertNull(SwipePath.forApp(Targets.DEFAULT, "other",NEXT,1080,2400));
        assertNull(SwipePath.forApp(Targets.DEFAULT, Targets.DOUYIN,NONE,1080,2400));
        assertNull(SwipePath.forApp(Targets.DEFAULT, Targets.DOUYIN,NEXT,2400,1080));
        assertNull(SwipePath.forApp(Targets.DEFAULT, Targets.PRACTICE,PREVIOUS,1080,2400));
    }
    @Test public void countsArePerSession() {
        SwipeStats old=new SwipeStats(), current=new SwipeStats();
        old.recognized=2;
        old.completed=1;
        old.cancelled=1;
        assertTrue(old.summary().contains("系统完成滑动 1 次"));
        assertEquals(0,current.completed+current.recognized+current.cancelled+current.rejected);
    }
}
