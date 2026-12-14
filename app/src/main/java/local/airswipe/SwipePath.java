package local.airswipe;

final class SwipePath {
    final int x, start, end, duration;
    private SwipePath(int w,int h,float column,float y1,float y2,int millis) {
        x=Math.round(w*column);
        start=Math.round(h*y1);
        end=Math.round(h*y2);
        duration=millis;
    }
    static SwipePath forApp(Targets targets, String app, Motion.Result direction, int width, int height) {
        if (!targets.supported(app) || direction == null || direction == Motion.Result.NONE
                || width<=0 || height<=width) return null;
        if (direction==Motion.Result.PREVIOUS)
            return new SwipePath(width,height,.46f,.29f,.73f,260);
        // Keep the initial touch above the lower interactive area of the feed.
        if (Targets.DOUYIN.equals(app))
            return new SwipePath(width,height,.54f,.55f,.19f,150);
        return new SwipePath(width,height,.46f,.73f,.29f,260);
    }
    boolean fits(int left,int top,int right,int bottom) {
        return x>=left && x<right && Math.min(start,end)>=top && Math.max(start,end)<bottom;
    }
}
