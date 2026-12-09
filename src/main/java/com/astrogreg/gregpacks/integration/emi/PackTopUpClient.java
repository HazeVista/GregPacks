package com.astrogreg.gregpacks.integration.emi;

public final class PackTopUpClient {

    private static final long TIMEOUT_MS = 3000L;

    private static int pendingSyncId = -1;
    private static Runnable pending;
    private static long startedAt;

    private PackTopUpClient() {}

    public static boolean isPending() {
        if (pending != null && System.currentTimeMillis() - startedAt > TIMEOUT_MS) pending = null;
        return pending != null;
    }

    public static void begin(int syncId, Runnable onAck) {
        pendingSyncId = syncId;
        pending = onAck;
        startedAt = System.currentTimeMillis();
    }

    public static void onAck(int syncId) {
        Runnable r = pending;
        if (r == null || syncId != pendingSyncId) return;
        pending = null;
        r.run();
    }
}
