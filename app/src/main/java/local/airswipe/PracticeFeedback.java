package local.airswipe;

final class PracticeFeedback {
    int up, down, fingerUp, fingerDown;
    boolean fingerHit;
    private int peak;
    private long until;
    void track(long now, int progress, Motion.Result result) {
        if (result != Motion.Result.NONE) {
            peak = result == Motion.Result.NEXT ? -100 : 100;
            until = now + Gestures.COOLDOWN_MS;
        } else if (now >= until || Math.abs(progress) > Math.abs(peak)) {
            peak = Math.max(-99, Math.min(99, progress));
            until = now + 450;
        }
    }
    String distance() {
        if (fingerHit && Math.abs(peak) == 100) return "手指挥动已识别";
        return "挥动幅度  " + (peak < 0 ? "↑ " : peak > 0 ? "↓ " : "") + Math.abs(peak) + "%";
    }
    Motion.Result last = Motion.Result.NONE;
    void accept(Motion.Result direction) { accept(direction, false); }
    void accept(Motion.Result direction, boolean finger) {
        if (direction == Motion.Result.NONE) return;
        last = direction;
        fingerHit = finger;
        if (finger && direction == Motion.Result.NEXT) fingerUp++;
        else if (finger) fingerDown++;
        else if (direction == Motion.Result.NEXT) up++;
        else down++;
    }
    String result() {
        if (fingerHit) return last == Motion.Result.NEXT ? "↑ 手指上挥 · 下一条" : "↓ 手指下挥 · 上一条";
        if (last == Motion.Result.NONE) return "还未识别到挥动";
        return last == Motion.Result.NEXT ? "↑  上挥 · 下一条" : "↓  下挥 · 上一条";
    }
    int total() { return up+down+fingerUp+fingerDown; }
    String counts() {
        return "手指    ↑ " + fingerUp + " 次     ↓ " + fingerDown + " 次\n整掌    ↑ " + up + " 次     ↓ " + down + " 次";
    }
    static String hint(boolean seen, boolean palm, boolean ready, boolean fingerReady) {
        if (!seen) return "未看到手，请在镜头前举手";
        if (ready && fingerReady) return "已就绪 · 整掌或手指";
        if (ready) return "整掌已就绪";
        if (fingerReady) return "手指已就绪，整掌请将四指朝向屏幕";
        return palm ? "已找到中位，请停稳" : "请将指尖垂直朝向屏幕";
    }
}
