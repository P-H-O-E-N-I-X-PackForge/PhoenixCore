package net.phoenix.core.integration.gregpacks.client;

/** The recipe fill waiting for the server to hand the ingredients over. */
public final class PackTopUpClient {

    private static final long TIMEOUT_MS = 3000L;

    private static int containerId = -1;
    private static Runnable pending;
    private static long startedAt;

    private PackTopUpClient() {}

    public static boolean isPending() {
        if (pending != null && System.currentTimeMillis() - startedAt > TIMEOUT_MS) pending = null;
        return pending != null;
    }

    public static void begin(int id, Runnable onReply) {
        containerId = id;
        pending = onReply;
        startedAt = System.currentTimeMillis();
    }

    public static void onReply(int id) {
        Runnable fill = pending;
        if (fill == null || id != containerId) return;
        pending = null;
        fill.run();
    }
}
