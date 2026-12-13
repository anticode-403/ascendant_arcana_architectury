package me.anticode.ascendant_arcana.mixin;

import me.anticode.ascendant_arcana.api.TagEntryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TagEntry.class)
public class TagEntryAccessor implements TagEntryAccess {
    @Shadow
    @Final
    private ResourceLocation id;

    @Shadow
    @Final
    private boolean tag;

    @Override
    public ResourceLocation ascendant_arcana$getId() {
        return id;
    }

    @Override
    public boolean ascendant_arcana$isTag() {
        return tag;
    }
}
