package ganymedes01.etfuturum.world.generate.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.common.util.ForgeDirection;

/** Picks a ruined portal for the biome. {@link RuinedPortal} finds the height and builds it. */
public class WorldGenRuinedPortal extends WorldGenerator {

    public static final String RUINED_PORTAL_LOOT = "ruined_portal";

    private final List<RuinedPortalTemplate> normalPortals = new ArrayList<>();
    private final List<RuinedPortalTemplate> giantPortals = new ArrayList<>();

    public WorldGenRuinedPortal() {
        for (int i = 1; i <= 10; i++) {
            normalPortals.add(new RuinedPortalTemplate("portal_" + i));
        }
        for (int i = 1; i <= 3; i++) {
            giantPortals.add(new RuinedPortalTemplate("giant_portal_" + i));
        }
    }

    public static boolean canGenerateIn(BiomeGenBase biome) {
        return RuinedPortalKind.forBiome(biome) != null;
    }

    /** Builds a portal with its middle at x, z. The y is not used, each portal finds its own height. */
    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        RuinedPortalKind kind = RuinedPortalKind.forBiome(world.getBiomeGenForCoords(x, z));
        if (kind == null) {
            return false;
        }
        List<RuinedPortalTemplate> templates = rand.nextInt(100) < 5 ? giantPortals : normalPortals;
        RuinedPortalTemplate template = templates.get(rand.nextInt(templates.size()));
        ForgeDirection direction = template.getFacingFromInt(rand.nextInt(4));

        RuinedPortal portal = new RuinedPortal(world, rand, kind, template, direction, x, z);
        if (!portal.isSpotFine()) {
            return false;
        }
        portal.build();
        return true;
    }
}
