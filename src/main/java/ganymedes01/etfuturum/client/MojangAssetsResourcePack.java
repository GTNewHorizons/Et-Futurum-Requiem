package ganymedes01.etfuturum.client;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

import com.google.common.collect.ImmutableSet;

import ganymedes01.etfuturum.core.assets.MojangAssets;

/**
 * Serves the textures downloaded by {@link MojangAssets}, and the ones made by {@link WoolRecolor},
 * {@link LayeredTextures},
 * {@link ModdedBoats} and {@link ModdedWood}, under the names they would have in our jar.
 */
public class MojangAssetsResourcePack implements IResourcePack {

    private final String root;

    private MojangAssetsResourcePack(String root) {
        this.root = root;
    }

    /**
     * Adds the regular textures right above vanilla, so any mod can override them and their .mcmeta files in our jar
     * still apply.
     */
    @SuppressWarnings("unchecked")
    public static void inject() {
        MojangAssetsResourcePack pack = new MojangAssetsResourcePack("");
        Minecraft.getMinecraft().defaultResourcePacks.add(1, pack);
        reload(pack);
    }

    /** Adds the textures of a {@link BuiltInResourcePack}. Must be called right before that pack is registered. */
    @SuppressWarnings("unchecked")
    public static void injectBuiltIn(String id) {
        MojangAssetsResourcePack pack = new MojangAssetsResourcePack("resourcepacks/" + id + "/");
        Minecraft.getMinecraft().defaultResourcePacks.add(pack);
        reload(pack);
    }

    private static void reload(IResourcePack pack) {
        IResourceManager resMan = Minecraft.getMinecraft()
            .getResourceManager();
        if (resMan instanceof SimpleReloadableResourceManager) {
            ((SimpleReloadableResourceManager) resMan).reloadResourcePack(pack);
        }
    }

    private String getPath(ResourceLocation resLoc) {
        return root + "assets/" + resLoc.getResourceDomain() + "/" + resLoc.getResourcePath();
    }

    private boolean isBed(ResourceLocation resLoc) {
        return root.isEmpty() && resLoc.getResourceDomain()
            .equals("minecraft") && WoolRecolor.isBed(resLoc.getResourcePath());
    }

    private boolean isLayered(ResourceLocation resLoc) {
        return root.isEmpty() && LayeredTextures.has(resLoc);
    }

    private boolean isModdedBoat(ResourceLocation resLoc) {
        return root.isEmpty() && ModdedBoats.has(resLoc);
    }

    private boolean isModdedWood(ResourceLocation resLoc) {
        return root.isEmpty() && ModdedWood.has(resLoc);
    }

    @Override
    public InputStream getInputStream(ResourceLocation resLoc) throws IOException {
        if (isBed(resLoc)) {
            return WoolRecolor.createBed(resLoc.getResourcePath());
        }
        if (isLayered(resLoc)) {
            return LayeredTextures.create(resLoc);
        }
        if (isModdedBoat(resLoc)) {
            return ModdedBoats.create(resLoc);
        }
        if (isModdedWood(resLoc)) {
            return ModdedWood.create(resLoc);
        }
        InputStream in = MojangAssets.open(getPath(resLoc));
        if (in == null) {
            throw new FileNotFoundException(getPath(resLoc));
        }
        return OldStyleTextures.apply(resLoc.getResourcePath(), WoolRecolor.apply(resLoc.getResourcePath(), in));
    }

    @Override
    public boolean resourceExists(ResourceLocation resLoc) {
        return isBed(resLoc) || isLayered(resLoc)
            || isModdedBoat(resLoc)
            || isModdedWood(resLoc)
            || MojangAssets.has(getPath(resLoc));
    }

    @Override
    public Set<String> getResourceDomains() {
        return ImmutableSet.of("minecraft", "etfuturum", "ironshulkerbox", "biomesoplenty", "witchery");
    }

    @Override
    public IMetadataSection getPackMetadata(IMetadataSerializer serializer, String section) {
        return null;
    }

    @Override
    public BufferedImage getPackImage() {
        return null;
    }

    @Override
    public String getPackName() {
        return "Et Futurum Requiem Mojang assets";
    }
}
