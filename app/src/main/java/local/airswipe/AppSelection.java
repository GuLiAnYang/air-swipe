package local.airswipe;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

final class AppSelection {
    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("air_swipe", Context.MODE_PRIVATE);
    }
    static Targets load(Context context) {
        return new Targets(prefs(context).getStringSet("apps", Targets.DEFAULT.apps));
    }
    static void save(Context context, Set<String> selection) {
        Targets targets = new Targets(selection);
        prefs(context).edit().putStringSet("apps", new HashSet<>(targets.apps)).apply();
        if (SwipeService.current != null) SwipeService.current.updateTargets(targets);
    }
}
