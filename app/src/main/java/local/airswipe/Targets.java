package local.airswipe;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

final class Targets {
    static final String DOUYIN = "com.ss.android.ugc.aweme";
    static final String HONGGUO = "com.phoenix.read";
    static final String AUTO = "standby";
    static final String PRACTICE = "practice";
    static final Targets DEFAULT = new Targets(Set.of(DOUYIN, HONGGUO));
    final Set<String> apps;

    Targets(Set<String> selection) {
        Set<String> copy = new LinkedHashSet<>();
        for (String pkg : selection) if (selectable(pkg)) copy.add(pkg);
        apps = Collections.unmodifiableSet(copy);
    }
    static boolean selectable(String pkg) {
        return pkg != null && pkg.indexOf('.') > 0 && !pkg.equals("local.airswipe")
                && !pkg.equals("com.android.settings") && !pkg.equals("com.android.systemui")
                && !pkg.endsWith(".permissioncontroller") && !pkg.endsWith(".packageinstaller");
    }
    boolean supported(String pkg) { return pkg != null && apps.contains(pkg); }
    String eligible(String active, boolean unlocked, boolean portrait) {
        return supported(active) && unlocked && portrait ? active : null;
    }
    boolean allow(String selected, String active, boolean unlocked, boolean portrait) {
        return selected != null && selected.equals(eligible(active, unlocked, portrait));
    }
}
