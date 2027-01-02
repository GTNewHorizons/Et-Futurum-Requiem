package ganymedes01.etfuturum.tileentities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.recipes.ModRecipes;

public class TileEntityNewBeacon extends TileEntityBeacon {

    private static final float[] WHITE = { 1, 1, 1 };
    private static final int SCAN_INTERVAL = 20;

    /** The colour the beam has from one height above the beacon up to the next piece. */
    public static class BeamPiece {

        public final int bottom;
        public final float[] color;

        BeamPiece(int bottom, float[] color) {
            this.bottom = bottom;
            this.color = color;
        }
    }

    private List<BeamPiece> beam;
    private long lastScan;

    /** From the bottom up. The glass is only looked at while somebody sees the beam. */
    @SideOnly(Side.CLIENT)
    public List<BeamPiece> getBeam() {
        long now = worldObj.getTotalWorldTime();
        if (beam == null || Math.abs(now - lastScan) >= SCAN_INTERVAL) {
            beam = scanGlass();
            lastScan = now;
        }
        return beam;
    }

    private List<BeamPiece> scanGlass() {
        List<BeamPiece> pieces = new ArrayList<>();
        pieces.add(new BeamPiece(0, WHITE));
        float[] color = null;
        for (int y = yCoord + 1; y < worldObj.getHeight(); y++) {
            float[] glass = getGlassColor(y);
            if (glass == null) continue;
            float[] mixed = color == null ? glass : mix(color, glass);
            if (!Arrays.equals(mixed, color)) pieces.add(new BeamPiece(y - yCoord, mixed));
            color = mixed;
        }
        return pieces;
    }

    private static float[] mix(float[] a, float[] b) {
        return new float[] { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2 };
    }

    private float[] getGlassColor(int y) {
        Block block = worldObj.getBlock(xCoord, y, zCoord);
        if (block.isAir(worldObj, xCoord, y, zCoord)) return null;
        ItemStack stack = new ItemStack(block, 1, block.getDamageValue(worldObj, xCoord, y, zCoord));
        for (int oreId : OreDictionary.getOreIDs(stack)) {
            int dye = getGlassDye(OreDictionary.getOreName(oreId));
            if (dye >= 0) return EntitySheep.fleeceColorTable[15 - dye];
        }
        return null;
    }

    /** The dye an ore name like "paneGlassLightBlue" ends with, or -1. */
    private static int getGlassDye(String oreName) {
        String name = oreName.toLowerCase(Locale.ROOT);
        if (!name.contains("glass")) return -1;
        int found = -1;
        int foundStart = name.length();
        for (int dye = 0; dye < ModRecipes.ore_dyes.length; dye++) {
            String color = ModRecipes.ore_dyes[dye].substring("dye".length())
                .toLowerCase(Locale.ROOT);
            int start = name.length() - color.length();
            if (start < foundStart && name.endsWith(color) && isWordStart(oreName, start)) {
                found = dye;
                foundStart = start;
            }
        }
        return found;
    }

    /** "glassTempered" ends with "red", but not with the word. */
    private static boolean isWordStart(String oreName, int start) {
        return Character.isUpperCase(oreName.charAt(start)) || !Character.isLetter(oreName.charAt(start - 1))
            || oreName.substring(0, start)
                .toLowerCase(Locale.ROOT)
                .endsWith("glass");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
