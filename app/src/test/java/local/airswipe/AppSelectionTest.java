package local.airswipe;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import static local.airswipe.Motion.Result.*;
import static org.junit.Assert.*;

public class AppSelectionTest {
    private static final String APP = "example.reader";
    private static final Targets custom = new Targets(Set.of(APP));

    @Test public void newInstallKeepsOnlyOriginalPair() {
        assertEquals(Set.of(Targets.DOUYIN,Targets.HONGGUO),Targets.DEFAULT.apps);
        assertNull(Targets.DEFAULT.eligible(APP,true,true));
    }
    @Test public void selectionIsASnapshot() {
        Set<String> selected = new HashSet<>(Set.of(APP,Targets.DOUYIN));
        Targets saved = new Targets(selected);
        selected.clear();
        assertTrue(saved.supported(APP));
        assertTrue(saved.supported(Targets.DOUYIN));
        assertFalse(saved.supported(Targets.HONGGUO));
    }
    @Test public void clearDoesNotRestoreDefaultsOrAllowAll() {
        Targets none = new Targets(Set.of());
        for (String name : Set.of(APP,Targets.DOUYIN,Targets.HONGGUO)) {
            assertNull(none.eligible(name,true,true));
            assertNull(SwipePath.forApp(none,name,NEXT,1080,2400));
        }
    }
    @Test public void serviceAndSystemControlsAreExcluded() {
        Targets t = new Targets(Set.of("local.airswipe","com.android.settings","com.android.systemui",
                "com.android.permissioncontroller","com.google.android.packageinstaller",Targets.AUTO,Targets.PRACTICE));
        assertTrue(t.apps.isEmpty());
    }
    @Test public void lockedLandscapeOrSwitchedWindowCannotReceiveSwipe() {
        assertTrue(custom.allow(APP,APP,true,true));
        assertFalse(custom.allow(APP,APP,false,true));
        assertFalse(custom.allow(APP,APP,true,false));
        assertFalse(custom.allow(APP,null,true,true));
        assertFalse(new Targets(Set.of(APP,Targets.DOUYIN)).allow(APP,Targets.DOUYIN,true,true));
    }
    @Test public void removedTargetRejectedBeforeDispatch() {
        assertTrue(Targets.DEFAULT.supported(Targets.DOUYIN));
        assertFalse(custom.allow(Targets.DOUYIN,Targets.DOUYIN,true,true));
        assertNull(SwipePath.forApp(custom,Targets.DOUYIN,NEXT,1080,2400));
    }
    @Test public void customUsesGenericPathAcrossPhoneResolutions() {
        for (int[] size: new int[][]{{720,1280},{1080,2400},{1220,2712},{1440,3200}}) {
            SwipePath next = SwipePath.forApp(custom, APP,NEXT,size[0],size[1]);
            SwipePath back = SwipePath.forApp(custom, APP,PREVIOUS,size[0],size[1]);
            assertTrue(next.fits(0,0,size[0],size[1]));
            assertEquals(260,next.duration);
            assertTrue(next.start>next.end);
            assertEquals(next.end,back.start);
            assertEquals(next.start,back.end);
        }
    }
}
