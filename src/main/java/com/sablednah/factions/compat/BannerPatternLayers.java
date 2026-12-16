package com.sablednah.factions.compat;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * A banner's design, in the shape newer versions have a vanilla class for.
 *
 * <p>1.20.1 keeps patterns as raw NBT on the block entity. This exists so the saved file says the
 * same thing on every line: the codec writes what 1.20.5's {@code BannerPatternLayers} reads, so a
 * 1.20.1 world taken up to 1.21.1 keeps the designs of the standards it recorded.</p>
 */
public record BannerPatternLayers(List<Layer> layers) {

    public static final BannerPatternLayers EMPTY = new BannerPatternLayers(List.of());

    public record Layer(ResourceLocation pattern, DyeColor color) {
        static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("pattern").forGetter(Layer::pattern),
                DyeColor.CODEC.fieldOf("color").forGetter(Layer::color)).apply(i, Layer::new));
    }

    public static final Codec<BannerPatternLayers> CODEC =
            Layer.CODEC.listOf().xmap(BannerPatternLayers::new, BannerPatternLayers::layers);

    /** What this banner carries, less the plain base that 1.20.1 lists as its first pattern. */
    public static BannerPatternLayers of(BannerBlockEntity banner) {
        List<Pair<Holder<BannerPattern>, DyeColor>> all = banner.getPatterns();
        List<Layer> out = new ArrayList<>();
        for (int i = 1; i < all.size(); i++) {
            DyeColor colour = all.get(i).getSecond();
            all.get(i).getFirst().unwrapKey()
                    .ifPresent(key -> out.add(new Layer(key.location(), colour)));
        }
        return new BannerPatternLayers(List.copyOf(out));
    }
}
