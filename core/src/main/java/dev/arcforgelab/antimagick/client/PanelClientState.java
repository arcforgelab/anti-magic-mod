package dev.arcforgelab.antimagick.client;

import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;

/** Client-only last snapshot for the currently open controller panel. */
public final class PanelClientState {
    private static PanelSnapshotPayload snapshot;
    public static void accept(PanelSnapshotPayload value) { snapshot = value; }
    public static PanelSnapshotPayload snapshot() { return snapshot; }
    private PanelClientState() {}
}
