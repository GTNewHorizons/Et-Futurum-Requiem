package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.lib.Reference;

public interface IDegradable {

    /**
     * Returns an int relative to the meta values regular coppers use.
     * Used to streamline the process of copper waxing, dewaxing and degrading.
     * <p>
     * Default copper blocks:
     * 0: Regular, No degredation
     * 1: Regular, Exposed
     * 2: Regular, Weathered
     * 3: Regular, Oxidized
     * 4: Variant, No degredation
     * 5: Variant, Exposed
     * 6: Variant, Weathered
     * 7: Variant, Oxidized
     * 8: Regular Waxed, No degredation
     * 9: Regular Waxed, Exposed
     * 10: Regular Waxed, Weathered
     * 11: Regular Waxed, Oxidized
     * 12: Variant Waxed, No degredation
     * 13: Variant Waxed, Exposed
     * 14: Variant Waxed, Weathered
     * 15: Variant Waxed, Oxidized
     *
     * @param meta World meta
     * @return A copper meta value from above.
     */
    int getCopperMeta(int meta);

    /**
     * BlockAccess-sensitive version of getCopperMeta
     *
     * @param world
     * @param x
     * @param y
     * @param z
     * @param meta
     * @return
     */
    default int getCopperMeta(IBlockAccess world, int x, int y, int z, int meta) {
        return getCopperMeta(meta);
    }

    /**
     * Deprecated, use getFinalCopperMeta(IBlockAccess world, int x, int y, int z, int meta, int worldMeta)
     */
    @Deprecated
    default int getFinalCopperMeta(int meta, int worldMeta) {
        return getCopperMeta(meta);
    }

    /**
     * A getCopperMeta copy that takes the actual meta value of the block into account.
     * Used by slabs to wrap the meta data from 0-7 or 8-15.
     *
     * @param meta      Copper meta
     * @param worldMeta World meta (Is always the meta value from before the copper changed and is the actual block
     *                  meta, not the copper ID)
     * @return A copper value from getCopperMeta.
     */
    default int getFinalCopperMeta(IBlockAccess world, int x, int y, int z, int meta, int worldMeta) {
        return getCopperMeta(world, x, y, z, meta);
    }

    /**
     * Returns a block ID depending on the meta input.
     * Used for copper stairs to return the blocks, since they're different blocks and not meta.
     *
     * @param meta
     * @return
     */
    Block getCopperBlockFromMeta(int meta);

    /**
     * Lets unwaxed copper age by one level now and then. The more of the copper within 4 steps is older, the likelier
     * it is, and it never gets ahead of a younger one.
     */
    default void tickDegradation(World world, int x, int y, int z, Random random) {
        int worldMeta = world.getBlockMetadata(x, y, z);
        int state = getCopperMeta(world, x, y, z, worldMeta);
        int level = state % 4;
        // On average one of these calls per block and day gets past the random number
        if (world.isRemote || state > 7
            || level == 3
            || random.nextFloat() >= 0.05688889F
            || !world.doChunksNearChunkExist(x, y, z, 4)) return;

        int older = 0;
        int same = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int steps = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (steps == 0 || steps > 4
                        || !(world.getBlock(x + dx, y + dy, z + dz) instanceof IDegradable copper)) continue;

                    int meta = world.getBlockMetadata(x + dx, y + dy, z + dz);
                    int otherState = copper.getCopperMeta(world, x + dx, y + dy, z + dz, meta);
                    if (otherState > 7) continue;
                    if (otherState % 4 < level) return;
                    if (otherState % 4 > level) {
                        older++;
                    } else {
                        same++;
                    }
                }
            }
        }

        float share = (older + 1F) / (older + same + 1F);
        if (random.nextFloat() < share * share * (level == 0 ? 0.75F : 1)) {
            int newMeta = getFinalCopperMeta(world, x, y, z, state + 1, worldMeta);
            setCopperBlock(getCopperBlockFromMeta(state + 1), newMeta, world, x, y, z);
        }
    }

    default void setCopperBlock(Block newBlock, int newMeta, World world, int x, int y, int z) {
        world.setBlock(x, y, z, newBlock, newMeta, 2);
    }

    String[] waxStrings = new String[] { "materialWax", "materialWaxcomb", "materialHoneycomb", "itemBeeswax" };

    static boolean isWaxableMaterial(ItemStack stack) {
        boolean slimeball = true;
        for (String waxString : waxStrings) {
            if (OreDictionary.doesOreNameExist(waxString)) {
                slimeball = false;
                if (EtFuturum.hasDictTag(stack, waxString)) {
                    return true;
                }
            }
        }
        return slimeball && EtFuturum.hasDictTag(stack, "slimeball");
    }

    default boolean tryWaxOnWaxOff(World world, int x, int y, int z, EntityPlayer entityPlayer) {
        boolean flag = false;
        boolean flag2 = false;
        int meta = getCopperMeta(world, x, y, z, world.getBlockMetadata(x, y, z));
        if (entityPlayer.getCurrentEquippedItem() != null) {
            ItemStack heldStack = entityPlayer.getCurrentEquippedItem();
            if (meta < 8) {
                if (isWaxableMaterial(heldStack)) {
                    flag = true;

                    if (!entityPlayer.capabilities.isCreativeMode && --heldStack.stackSize <= 0) {
                        entityPlayer.inventory.setInventorySlotContents(entityPlayer.inventory.currentItem, null);
                    }

                    entityPlayer.inventoryContainer.detectAndSendChanges();
                }
            }
            if (heldStack.getItem()
                .getToolClasses(heldStack)
                .contains("axe") && (meta % 4 != 0 || meta > 7)) {
                heldStack.damageItem(1, entityPlayer);
                if (meta < 8) {
                    flag2 = true;
                } else {
                    flag = true;
                }
            }
            int waxMeta;
            Block block;
            if (flag && !flag2) {
                waxMeta = meta > 7 ? meta % 8 : (meta % 8 + 8);
                block = getCopperBlockFromMeta(waxMeta);
                setCopperBlock(
                    block,
                    getFinalCopperMeta(world, x, y, z, waxMeta, world.getBlockMetadata(x, y, z)),
                    world,
                    x,
                    y,
                    z);
                playWaxSound(world, x, y, z, meta < 8 ? 0 : 1);
                spawnParticles(world, x, y, z, meta < 8 ? 0 : 1);
            } else if (!flag && flag2) {
                block = getCopperBlockFromMeta(meta - 1);
                setCopperBlock(
                    block,
                    getFinalCopperMeta(world, x, y, z, meta - 1, world.getBlockMetadata(x, y, z)),
                    world,
                    x,
                    y,
                    z);
                playWaxSound(world, x, y, z, 2);
                spawnParticles(world, x, y, z, 2);
            }
        }
        return flag || flag2;
    }

    /** @param type the same as for spawnParticles */
    default void playWaxSound(World world, int x, int y, int z, int type) {
        String sound = switch (type) {
            case 0 -> ":item.honeycomb.wax_on";
            case 1 -> ":item.axe.wax_off";
            default -> ":item.axe.scrape";
        };
        world.playSoundEffect(
            x + 0.5,
            y + getMiddle(world, x, y, z),
            z + 0.5,
            Reference.MCAssetVer + sound,
            1,
            0.9F + world.rand.nextInt(3) * 0.1F);
    }

    /** How far above y the middle of the block is, or of all of its parts. */
    default double getMiddle(World world, int x, int y, int z) {
        return 0.5;
    }

    /**
     * @param world
     * @param x
     * @param y
     * @param z
     * @param type  0: Wax on 1: Wax off 2: Oxidation Scrape
     */
    default void spawnParticles(World world, int x, int y, int z, int type) {
        if (!world.isRemote) return;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int count = 3 + world.rand.nextInt(3);
            for (int i = 0; i < count; i++) {
                double spotX = x + getSpot(side.offsetX, world.rand);
                double spotY = y + getSpot(side.offsetY, world.rand);
                double spotZ = z + getSpot(side.offsetZ, world.rand);
                switch (type) {
                    case 0 -> CustomParticles.spawnCopperWaxOnParticle(world, spotX, spotY, spotZ);
                    case 1 -> CustomParticles.spawnCopperWaxOffParticle(world, spotX, spotY, spotZ);
                    default -> CustomParticles.spawnCopperScrapeParticle(world, spotX, spotY, spotZ);
                }
            }
        }
    }

    /** Along one axis of a block: 0.05 outside of it if the side faces that way, otherwise anywhere. */
    static double getSpot(int sideOffset, Random random) {
        return sideOffset == 0 ? random.nextDouble() : 0.5 + sideOffset * 0.55;
    }
}
