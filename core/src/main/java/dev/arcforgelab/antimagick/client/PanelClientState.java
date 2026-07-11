package dev.arcforgelab.antimagick.client;

import dev.arcforgelab.antimagick.network.PanelSnapshotPayload;
import dev.arcforgelab.antimagick.network.ConsoleResponsePayload;
import java.util.ArrayList;
import java.util.List;

/** Client-only last snapshot for the currently open controller panel. */
public final class PanelClientState {
    private static PanelSnapshotPayload snapshot;
    private static final List<ConsoleResponsePayload> consoleResponses = new ArrayList<>();
    public static void accept(PanelSnapshotPayload value) { snapshot = value; }
    public static PanelSnapshotPayload snapshot() { return snapshot; }
    public static void acceptConsoleResponse(ConsoleResponsePayload value) { consoleResponses.add(value); }
    public static List<ConsoleResponsePayload> drainConsoleResponses() {
        List<ConsoleResponsePayload> result = List.copyOf(consoleResponses);
        consoleResponses.clear();
        return result;
    }
    private PanelClientState() {}
}
