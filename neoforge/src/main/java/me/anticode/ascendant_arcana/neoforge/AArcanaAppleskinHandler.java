package me.anticode.ascendant_arcana.neoforge;

import me.anticode.ascendant_arcana.AscendantArcana;
import net.neoforged.bus.api.SubscribeEvent;
import squeek.appleskin.api.event.HUDOverlayEvent;

public class AArcanaAppleskinHandler {
    @SubscribeEvent
    public void HUDOverlayEvent(HUDOverlayEvent event) {
        if (AscendantArcana.config.disable_xp && AscendantArcana.clientConfig.hide_xp_bar) {
            event.y += 6;
        }
    }
}
