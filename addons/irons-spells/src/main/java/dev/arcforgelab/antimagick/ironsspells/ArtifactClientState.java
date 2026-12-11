package dev.arcforgelab.antimagick.ironsspells;

/** Client mirror used by Iron's client-only visibility-ring check. */
public final class ArtifactClientState {
    private static volatile boolean suppressed;

    public static boolean isSuppressed() {
        return suppressed;
    }

    public static void setSuppressed(boolean value) {
        suppressed = value;
    }

    private ArtifactClientState() {}
}
