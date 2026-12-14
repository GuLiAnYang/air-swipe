package local.airswipe;

/** Session totals only. A completed gesture does not certify a change of video. */
final class SwipeStats {
    int recognized, completed, cancelled, rejected;
    String summary() {
        return "本轮识别 " + recognized + " 次 · 系统完成滑动 " + completed
                + " 次\n取消 " + cancelled + " 次 · 未发出 " + rejected + " 次";
    }
}
