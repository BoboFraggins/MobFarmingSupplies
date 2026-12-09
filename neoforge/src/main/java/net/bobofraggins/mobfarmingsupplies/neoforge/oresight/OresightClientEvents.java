package net.bobofraggins.mobfarmingsupplies.neoforge.oresight;

import net.bobofraggins.mobfarmingsupplies.oresight.OresightClient;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** NeoForge hooks for Oresight's x-ray outlines (see {@link OresightClient}). */
public final class OresightClientEvents {

    private OresightClientEvents() {}

    /** Game bus: submitted with the world's other custom geometry. */
    public static void onRenderLevel(SubmitCustomGeometryEvent event) {
        OresightClient.render(event.getPoseStack(), event.getSubmitNodeCollector());
    }
}
