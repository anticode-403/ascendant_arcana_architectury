package me.anticode.ascendant_arcana.config;

import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Gui.Excluded;
import me.shedaniel.autoconfig.annotation.ConfigEntry.Category;
import me.shedaniel.autoconfig.serializer.PartitioningSerializer;

@Config(name="ascendant_arcana")
public class ClientConfigWrapper extends PartitioningSerializer.GlobalData {
    @Category("client")
    @Excluded
    public ClientConfig clientConfig = new ClientConfig();
}
