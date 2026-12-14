package local.airswipe;
import org.junit.Test;
import static org.junit.Assert.*;
public class FingerPoseTest {
    static float[] pose(int mask,float tilt) {
        float[] xyz=new float[63];
        for (int i=0;i<4;i++) {
            float sine=(mask & 1<<i)==0 ? 0 : tilt;
            int tip=3*(8+4*i);
            xyz[tip+1]=sine*.04f;
            xyz[tip+2]=-.04f*(float)Math.sqrt(1-sine*sine);
        }
        return xyz;
    }
    @Test public void perFingerNeutral() {
        FingerPose p=new FingerPose();
        for(int mask=0;mask<16;mask++) {
            p.read(pose(mask,-.8f));
            assertEquals(15^mask,p.neutral);
        }
    }
    @Test public void thumbAndTranslationIgnored() {
        FingerPose p=new FingerPose();
        float[] points=pose(0,0);
        for(int i=0;i<21;i++) points[i*3+1]+=.22f;
        points[13]=1;
        p.read(points);
        assertEquals(15,p.neutral);
    }
    @Test public void rejectParallelAwayOrMissing() {
        FingerPose p=new FingerPose();
        float[] points=pose(15,1);
        p.read(points);
        assertEquals(0,p.neutral);
        points[25]=0;
        points[26]=.04f;
        p.read(points);
        assertEquals(0,p.neutral);
        p.read(new float[63]);
        assertEquals(0,p.neutral);
    }
}
