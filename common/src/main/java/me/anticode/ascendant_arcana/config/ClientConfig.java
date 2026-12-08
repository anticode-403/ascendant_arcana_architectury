package me.anticode.ascendant_arcana.config;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Comment;

@Config(name = "client")
public class ClientConfig implements ConfigData {
    @Comment("Hiding the XP bar can sometimes cause issues with other mods that modify the HUD, this mitigates those issues.")
    public boolean hide_xp_bar = true;
}
