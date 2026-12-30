package ganymedes01.etfuturum.world.generate.structure;

import java.util.Random;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** The kinds of ruined portals. A biome has one of them or none. */
enum RuinedPortalKind {

    OCEAN(0.8F, true, Place.SEA_FLOOR),
    SWAMP(0.5F, false, Place.SEA_FLOOR),
    JUNGLE(0.8F, false, Place.ON_GROUND),
    DESERT(0, false, Place.PARTLY_BURIED),
    MOUNTAIN(0.2F, true, Place.INSIDE_MOUNTAIN, Place.ON_GROUND),
    STANDARD(0.2F, true, Place.UNDERGROUND, Place.ON_GROUND);

    enum Place {

        ON_GROUND,
        SEA_FLOOR,
        PARTLY_BURIED,
        INSIDE_MOUNTAIN,
        UNDERGROUND;

        /** Whether the air of the template is dug out. Otherwise the blocks of the world stay there. */
        boolean hasAirPocket() {
            return this == INSIDE_MOUNTAIN || this == UNDERGROUND;
        }
    }

    final float mossiness;
    final boolean canBeCold;
    private final Place[] places;

    RuinedPortalKind(float mossiness, boolean canBeCold, Place... places) {
        this.mossiness = mossiness;
        this.canBeCold = canBeCold;
        this.places = places;
    }

    Place pickPlace(Random rand) {
        return places[rand.nextInt(places.length)];
    }

    /** Null if the biome has no portals. The first match counts, many biomes have several types. */
    static RuinedPortalKind forBiome(BiomeGenBase biome) {
        if (biome == null || isAnyOf(biome, Type.NETHER, Type.END)) {
            return null;
        }
        if (isAnyOf(biome, Type.OCEAN) && !isAnyOf(biome, Type.RIVER)) {
            return OCEAN;
        }
        if (isAnyOf(biome, Type.SWAMP)) {
            return SWAMP;
        }
        if (isAnyOf(biome, Type.JUNGLE)) {
            return JUNGLE;
        }
        if (biome == BiomeGenBase.desert) {
            return DESERT;
        }
        // 163 and 164 are the mutated savannas
        if (isAnyOf(biome, Type.MOUNTAIN, Type.MESA) || biome == BiomeGenBase.savannaPlateau
            || biome == BiomeGenBase.stoneBeach
            || biome.biomeID == 163
            || biome.biomeID == 164) {
            return MOUNTAIN;
        }
        if (isAnyOf(
            biome,
            Type.BEACH,
            Type.RIVER,
            Type.CONIFEROUS,
            Type.FOREST,
            Type.MUSHROOM,
            Type.SAVANNA,
            Type.PLAINS,
            Type.SNOWY)) {
            return STANDARD;
        }
        return null;
    }

    private static boolean isAnyOf(BiomeGenBase biome, Type... types) {
        for (Type type : types) {
            if (BiomeDictionary.isBiomeOfType(biome, type)) {
                return true;
            }
        }
        return false;
    }
}
