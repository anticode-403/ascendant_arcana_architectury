package me.anticode.ascendant_arcana.fabric.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.anticode.ascendant_arcana.client.config.AArcanaConfigScreen;

public class AArcanaModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return AArcanaConfigScreen::create;
    }
}
