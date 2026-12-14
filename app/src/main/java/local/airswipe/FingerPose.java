package local.airswipe;

/** Model world coordinates. The direction from the middle joint to the tip is
 * independent of translation. Positive Y is down, negative Z faces the lens. */
final class FingerPose {
    final float[] slope = new float[4];
    int neutral;
    void read(float[] xyz) {
        neutral = 0;
        for (int i=0; i<4; i++) {
            int joint = 3*(6+4*i), tip = joint+6;
            float dx = xyz[tip]-xyz[joint];
            float dy = xyz[tip+1]-xyz[joint+1];
            float dz = xyz[tip+2]-xyz[joint+2];
            float length = (float)Math.sqrt(dx*dx+dy*dy+dz*dz);
            slope[i] = length > .009f ? dy/length : Float.NaN;
            if (Math.abs(slope[i]) <= .48f && -dz >= .68f*length)
                neutral |= 1<<i;
        }
    }
}
