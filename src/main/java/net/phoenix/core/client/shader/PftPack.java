package net.phoenix.core.client.shader;

import net.irisshaders.iris.Iris;

/**
 * Whether the PFT shader pack is the one running. Refers to Iris, so only call it from code that is only loaded when
 * Iris is present (the Iris mixins).
 */
public final class PftPack {

    private PftPack() {}

    /** True when Iris has a shader pack on and its name starts with "PFT" (for example the PFT-Spike folder). */
    public static boolean active() {
        if (!Iris.isPackInUseQuick()) return false;
        String name = Iris.getCurrentPackName();
        return name != null && name.regionMatches(true, 0, "PFT", 0, 3);
    }
}
