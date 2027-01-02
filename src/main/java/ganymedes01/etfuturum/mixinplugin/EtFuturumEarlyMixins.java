package ganymedes01.etfuturum.mixinplugin;

import static ganymedes01.etfuturum.lib.Reference.MOD_ID;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.launchwrapper.Launch;

import org.spongepowered.asm.mixin.MixinEnvironment;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import ganymedes01.etfuturum.compat.CompatMisc;
import ganymedes01.etfuturum.configuration.ConfigBase;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions;
import ganymedes01.etfuturum.configuration.configs.ConfigEntities;
import ganymedes01.etfuturum.configuration.configs.ConfigMixins;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.configuration.configs.ConfigTweaks;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;
import ganymedes01.etfuturum.lib.Reference;

@IFMLLoadingPlugin.Name("EtFuturumEarlyMixins")
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class EtFuturumEarlyMixins implements IFMLLoadingPlugin, IEarlyMixinLoader {

    public static final MixinEnvironment.Side side = MixinEnvironment.getCurrentEnvironment()
        .getSide();

    public void initConfigs() {
        final String configDir = "config" + File.separator + MOD_ID;

        // File from before Et Futurum Requiem (Not in a subdirectory)
        File olderFile = new File(Launch.minecraftHome, "config" + File.separator + "etfuturum.cfg");
        // File from before Et Futurum Requiem 2.2.2
        File oldFile = new File(Launch.minecraftHome, configDir + File.separator + "etfuturum.cfg");

        oldFile.getParentFile()
            .mkdirs();
        if (olderFile.exists()) {
            try {
                Files.copy(olderFile.toPath(), oldFile.toPath());
            } catch (Exception e) {
                e.printStackTrace();
            }
            olderFile.delete();
            Reference.launchConfigWarning = true;
        }

        if (oldFile.exists()) {
            Reference.launchConfigWarning = true;
        }

        ConfigBase.initializeConfigs();

        // if(oldFile.exists()) {
        // ConfigBase.loadBaseConfig(oldFile);
        // }

        CompatMisc.doLwjgl3ifyCompat();
    }

    @Override
    public String getMixinConfig() {
        return "mixins." + MOD_ID + ".early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {

        initConfigs();

        List<String> mixins = new ArrayList<>();

        mixins.add("villagerdoors.MixinEntityAIDoorInteract");

        if (side == MixinEnvironment.Side.CLIENT) {
            mixins.add("signs.MixinTileEntitySignRenderer_WoodTexture");
        }

        if (ConfigMixins.endPortalFix) {
            mixins.add("endportal.MixinBlockEndPortal");
        }

        if (ConfigSounds.endPortalFillSounds) {
            mixins.add("endportal.MixinItemEnderEye");
        }

        if (ConfigBlocksItems.enableNewBoats) {
            mixins.add("boatstat.MixinEntityPlayer");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("boatcamera.client.MixinEntity");
            }
        }

        if (ConfigMixins.fenceWallConnectFix) {
            mixins.add("fencewallconnect.MixinBlockWall");
            mixins.add("fencewallconnect.MixinBlockFence");
        }

        if (ConfigMixins.stepHeightFix) {
            mixins.add("stepfix.MixinEntity");
        }

        if (ConfigMixins.enableSpectatorMode) {
            mixins.add("spectator.MixinGameType");
            mixins.add("spectator.MixinEntity");
            mixins.add("spectator.MixinWorld");
            mixins.add("spectator.MixinWorldServer");
            mixins.add("spectator.MixinEntityPlayer");
            mixins.add("spectator.MixinNetHandlerPlayServer");
            mixins.add("spectator.MixinInventoryPlayer");
            mixins.add("spectator.MixinContainerChest");
            mixins.add("spectator.MixinSlot");
            mixins.add("spectator.MixinCommandGameMode");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("spectator.client.MixinEntityRenderer");
                mixins.add("spectator.client.MixinEntityPlayer");
                mixins.add("spectator.client.MixinWorldRenderer");
            }
        }

        if (ConfigMixins.avoidDroppingItemsWhenClosing) {
            mixins.add("closedrops.MixinEntityPlayerMP");
        }

        if (ConfigMixins.enableElytra) {
            mixins.add("elytra.MixinEntityPlayer");
            mixins.add("elytra.MixinEntityTrackerEntry");
            mixins.add("elytra.MixinNetHandlerPlayServer");
            mixins.add("elytra.lowpose.MixinEntityPlayer");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("elytra.client.MixinEntityPlayerSP");
                mixins.add("elytra.client.MixinModelBiped");
                mixins.add("elytra.client.MixinRenderPlayer");
                mixins.add("elytra.lowpose.client.MixinEntityPlayer");
                mixins.add("elytra.lowpose.client.MixinEntityRenderer");
            }
        }

        if (ConfigMixins.enableDoWeatherCycle) {
            mixins.add("doweathercycle.MixinCommandHandler");
            mixins.add("doweathercycle.MixinWorldInfo");
        }

        if (ConfigMixins.enableRandomTickSpeed) {
            mixins.add("randomtickspeed.MixinWorldServer");
            mixins.add("randomtickspeed.MixinGameRules");
        }

        if ((ConfigWorld.endFlashes || ConfigWorld.modernEndAmbientColor || ConfigWorld.modernBlockLightTint)
            && side == MixinEnvironment.Side.CLIENT) {
            mixins.add("endflashes.client.MixinEntityRenderer");
        }

        if (ConfigWorld.endFlashes && side == MixinEnvironment.Side.CLIENT) {
            mixins.add("endflashes.client.MixinRenderGlobal");
        }

        if (ConfigWorld.modernLightmapGamma && side == MixinEnvironment.Side.CLIENT) {
            mixins.add("modernlightmap.client.MixinEntityRenderer");
        }

        if ((ConfigWorld.modernBlockLightTint || ConfigWorld.modernNightVision)
            && side == MixinEnvironment.Side.CLIENT) {
            mixins.add("modernblocklight.client.MixinEntityRenderer");
        }

        if (ConfigMixins.creativeFlightSpeedModifier > 1 || ConfigTweaks.creativeFlightVerticalModifier > 1) {
            mixins.add("flyspeed.MixinEntityPlayer");
        }

        if (ConfigMixins.bouncyBeds) {
            mixins.add("bouncybeds.MixinBlockBed");
        }

        if (ConfigMixins.newHurtSounds) {
            mixins.add("sounds.MixinEntityPlayer");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("sounds.client.MixinEntityClientPlayerMP");
            }
        }

        if (ConfigMixins.newMobSounds) {
            mixins.add("sounds.MixinEntitySnowman");
            mixins.add("sounds.MixinEntitySkeleton");
            mixins.add("sounds.MixinEntitySquid");
            mixins.add("sounds.MixinEntityWitch");
        }

        if (ConfigMixins.floorCeilingButtons) {
            mixins.add("floorceilbutton.MixinBlockButton");
        }

        if (ConfigTweaks.heldLanternPose && ConfigBlocksItems.enableLantern && side == MixinEnvironment.Side.CLIENT) {
            mixins.add("lanternpose.client.MixinModelBiped");
            mixins.add("lanternpose.client.MixinItemRenderer");
        }

        if (ConfigMixins.newEnderEyeSounds) {
            mixins.add("sounds.MixinItemEnderEye");
            mixins.add("sounds.MixinEntityEnderEye");
        }

        if (ConfigMixins.newEnchantingSounds) {
            mixins.add("sounds.MixinContainerEnchantment");
        }

        if (ConfigMixins.newFishingRodSounds) {
            mixins.add("sounds.MixinItemFishingRod");
        }

        if (ConfigMixins.newBeaconSounds) {
            mixins.add("sounds.MixinTileEntityBeacon");
        }

        if (ConfigMixins.hoeTilling) {
            mixins.add("sounds.MixinItemHoe");
        }

        if (ConfigMixins.enableObservers) {
            mixins.add("observer.MixinWorld");
            mixins.add("observer.MixinWorldServer");
            mixins.add("observer.MixinChunk");
            mixins.add("observer.MixinTileEntityPiston");
            mixins.add("observer.MixinBlockNote");
            mixins.add("observer.MixinTileEntityNote");
        }

        if (ConfigMixins.arrowFallingFix) {
            mixins.add("fallingarrowfix.MixinEntityArrow");
        }

        if (ConfigMixins.blockHopperInteraction) {
            mixins.add("blockinventories.MixinTileEntityHopper");
        }

        if (ConfigMixins.collidedThrowableFix) {
            mixins.add("projectilecollidefix.MixinEntityThrowable");
        }

        if (ConfigMixins.postTreeGenEvent && ConfigEntities.enableBees) {
            mixins.add("posttreegen.MixinWorldGenAbstractTree");
        }

        if (ConfigBlocksItems.enableDyedBeds) {
            mixins.add("dyedbeds.MixinItemBed");
        }

        if (ConfigBlocksItems.enableDeepslate || ConfigBlocksItems.enableTuff || ConfigBlocksItems.enableStones) {
            mixins.add("oreveins.MixinWorldGenMinable");
        }

        if (ConfigMixins.ladderTrapdoors) {
            mixins.add("laddertrapdoors.MixinBlockLadder");
            mixins.add("laddertrapdoors.MixinBlockTrapdoor");
        }

        if (ConfigMixins.signs) {
            mixins.add("signs.MixinBlockSign");
            mixins.add("signs.MixinItemSign");
            mixins.add("signs.MixinTileEntitySign");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("signs.MixinTileEntitySignRenderer");
                mixins.add("signs.MixinS33PacketUpdateSign");
            }
        }

        if (ConfigMixins.betterPistons) {
            mixins.add("pistons.MixinBlockPistonBase");
            mixins.add("pistons.MixinBlockPistonMoving");
            mixins.add("pistons.MixinTileEntityPiston");
            mixins.add("pistons.PistonAccessor");
        }

        if (ConfigMixins.soulFire) {
            mixins.add("soulfire.MixinBlockFire");
            if (loadedCoreMods.stream()
                .anyMatch(name -> name.contains("rple"))) { // RPLE compat
                mixins.add("soulfire.MixinBlockFireRPLE");
            }
            mixins.add("soulfire.MixinEntity");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("soulfire.MixinRenderBlocks");
            }
        }

        if (ConfigMixins.hideSingleLevelEnchants) {
            mixins.add("singlelevel.MixinEnchantment");
        }

        if (ConfigMixins.fireproofItems) {
            mixins.add("uninflammableitem.MixinEntityItem");
        }

        if (ConfigMixins.enableJumpClimbing) {
            mixins.add("isLadderFix.MixinEntityLivingBase");
        }

        if (ConfigMixins.adjustedLiquidPhysics) {
            mixins.add("liquidphysics.MixinEntity");
            mixins.add("liquidphysics.MixinWorld");
            mixins.add("liquidphysics.MixinBlockLiquid");
        }

        if (ConfigMixins.liquidItemFloat) {
            mixins.add("liquidphysics.MixinEntityItem");
        }

        if (ConfigMixins.riddenHorsesInWater) {
            mixins.add("horsewater.MixinEntityHorse");
        }

        if (false) { // Does not work for some reason, investigate in 2.6.1
            mixins.add("darkspawns.MixinEntityMob");
        }

        if (side == MixinEnvironment.Side.CLIENT) {
            if (ConfigMixins.dustUnderFallingBlocks) {
                mixins.add("blockfallingparticles.client.MixinBlockFalling");
            }

            if (ConfigMixins.adjustedAttenuation) {
                mixins.add("sounds.client.MixinSoundManager_Attenuation");
            }

            if (ConfigMixins.boundedBlockBreakingParticles) {
                mixins.add("boundedparticles.client.MixinEffectRenderer");
            }

            if (ConfigMixins.furnaceCrackle) {
                mixins.add("sounds.client.MixinBlockFurnace");
            }

            if (ConfigEnchantsPotions.enableSwiftSneak) {
                mixins.add("swiftsneak.client.MixinMovementInputFromOptions");
            }

            if (ConfigMixins.flowerPotFixes) {
                mixins.add("flowerpotfix.client.MixinRenderBlocks");
            }

            if (ConfigMixins.colorGrassBlockItemSides) {
                mixins.add("coloredgrassitem.client.MixinRenderBlocks");
            }

            if (ConfigMixins.worldSaveThumbnails) {
                mixins.add("worldthumbnail.client.MixinGuiSelectWorld");
                mixins.add("worldthumbnail.client.MixinGuiSelectWorldList");
            }

            if (ConfigMixins.languageSearch) {
                mixins.add("languagesearch.client.MixinGuiLanguage");
                mixins.add("languagesearch.client.MixinGuiLanguage$MixinList");
            }

            if (ConfigMixins.modernLoadingScreen) {
                mixins.add("worldthumbnail.client.MixinLoadingScreenRenderer");
                mixins.add("worldthumbnail.client.MixinGuiDownloadTerrain");
                mixins.add("worldthumbnail.client.MixinMinecraft_LoadingBridge");
                mixins.add("worldthumbnail.MixinMinecraftServer");
                mixins.add("worldthumbnail.MixinChunkProviderServer");
            }
        }

        if (ConfigMixins.thinPanes) {
            mixins.add("thinpanes.MixinBlockPane");
            if (side == MixinEnvironment.Side.CLIENT) {
                mixins.add("thinpanes.MixinRenderBlocks");
            }
        }

        if (ConfigMixins.enablePlayersSleepingPecentageGamerule) {
            mixins.add("playerssleepingpercentage.MixinWorldServer");
        }

        if (ConfigEntities.enableFoxes) {
            mixins.add("foxes.MixinEntityLivingBase");
            mixins.add("foxes.MixinEntityWolf");
        }

        if (ConfigEntities.enableModernWither) {
            mixins.add("wither.MixinBlockSkull_OnPlacingWitherSkull");
        }

        if (ConfigEntities.enableStray) {
            mixins.add("stray.MixinEntitySkeleton");
        }

        if (ConfigBlocksItems.enableTippedArrows) {
            mixins.add("tippedarrow.MixinEntityArrow");
        }

        if (ConfigEntities.enableVillagerZombies) {
            mixins.add("zombievillager.MixinEntityZombie");
        }

        return mixins;
    }

    @Override
    public String[] getASMTransformerClass() {
        return null;
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {

    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
