package ganymedes01.etfuturum.wither;

import net.minecraft.block.Block;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.stats.AchievementList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.blocks.BlockSoulSoil;

public class WitherSpawnHelper {

    // spotless:off
    private static final int[][] PATTERN_BASE = {
        {0,2,-1}, {0,2,0}, {0,2,1}, // Top row of skulls
        {0,1,-1}, {0,1,0}, {0,1,1}, // Middle row: soul sand / soil
                  {0,0,0}           // last row: soul sand / soil
    };

    private static final int[][] FORWARD = {
        {1,0,0}, {0,1,0}, {0,0,1}
    };

    private static final int[][][] PERPENDICULAR = {
        {{0,1,0}, {0,-1,0}, {0,0,1}, {0,0,-1}},  // forward = +X
        {{1,0,0}, {-1,0,0}, {0,0,1}, {0,0,-1}},  // forward = +Y
        {{1,0,0}, {-1,0,0}, {0,1,0}, {0,-1,0}},  // forward = +Z
    };
    // spotless:on

    // rotation: 0: +x, 1: -x, 2: +y, 3: -y, 4: +z, 5: -z; x: right; y: up; z: forward
    private static boolean matchPattern(int[][] pattern, World w, int x, int y, int z, int offset, int rotation) {
        int[] f = FORWARD[rotation / 4];
        int[] u = PERPENDICULAR[rotation / 4][rotation % 4];

        int k = offset - 1;
        int ox = x - k * f[0] - 2 * u[0];
        int oy = y - k * f[1] - 2 * u[1];
        int oz = z - k * f[2] - 2 * u[2];

        if (oy < 0) return false;

        for (int i = 0; i < pattern.length; i++) {
            int dx = pattern[i][0];
            int dy = pattern[i][1];
            int dz = pattern[i][2];

            int wx = ox + dy * u[0] + dz * f[0];
            int wy = oy + dy * u[1] + dz * f[1];
            int wz = oz + dy * u[2] + dz * f[2];

            boolean isHead = i < 3;
            if (isHead ? !isWitherSkull(w, wx, wy, wz) : !isSoulSand(w, wx, wy, wz)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchWitherBody(int[][] pattern, World w, int x, int y, int z, int offset, int rotation) {
        int[] f = FORWARD[rotation / 4];
        int[] u = PERPENDICULAR[rotation / 4][rotation % 4];

        int k = offset - 1;
        int ox = x - k * f[0] - 2 * u[0];
        int oy = y - k * f[1] - 2 * u[1];
        int oz = z - k * f[2] - 2 * u[2];

        if (oy < 0) return false;

        for (int i = 3; i < pattern.length; i++) {
            int dx = pattern[i][0];
            int dy = pattern[i][1];
            int dz = pattern[i][2];

            int wx = ox + dy * u[0] + dz * f[0];
            int wy = oy + dy * u[1] + dz * f[1];
            int wz = oz + dy * u[2] + dz * f[2];

            if (!isSoulSand(w, wx, wy, wz)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWitherSkull(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) != Blocks.skull) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileEntitySkull && ((TileEntitySkull) te).func_145904_a() == 1;
    }

    private static boolean isSoulSand(World w, int x, int y, int z) {
        return w.getBlock(x, y, z) == Blocks.soul_sand || w.getBlock(x, y, z) instanceof BlockSoulSoil;
    }

    // ox, oy, oz: foot of the T; u: from the foot to the heads; f: along the arms
    private static void summon(World w, int ox, int oy, int oz, int[] u, int[] f) {
        BlockPos[] body = new BlockPos[PATTERN_BASE.length];
        int[] removed = new int[body.length];
        for (int i = 0; i < body.length; i++) {
            int up = PATTERN_BASE[i][1];
            int side = PATTERN_BASE[i][2];
            int x = ox + up * u[0] + side * f[0];
            int y = oy + up * u[1] + side * f[1];
            int z = oz + up * u[2] + side * f[2];
            body[i] = new BlockPos(x, y, z);
            removed[i] = Block.getIdFromBlock(w.getBlock(x, y, z));
            w.setBlock(x, y, z, Blocks.air, 0, 2); // 2: tell the clients, but not the neighbours yet
        }
        for (int i = 0; i < body.length; i++) {
            w.playAuxSFX(2001, body[i].x, body[i].y, body[i].z, removed[i]); // breaking particles and sound
        }

        EntityWither wither = new EntityWither(w);
        float yaw = f[0] != 0 ? 0F : 90F;
        wither.setLocationAndAngles(ox + 0.5D, oy + 0.55D, oz + 0.5D, yaw, 0F);
        wither.renderYawOffset = yaw;
        wither.func_82206_m(); // starts charging

        for (EntityPlayer player : w
            .getEntitiesWithinAABB(EntityPlayer.class, wither.boundingBox.expand(50D, 50D, 50D))) {
            player.triggerAchievement(AchievementList.field_150963_I);
        }
        w.spawnEntityInWorld(wither);

        for (BlockPos pos : body) {
            w.notifyBlockChange(pos.x, pos.y, pos.z, Blocks.air);
        }
    }

    public static boolean checkWitherPattern(World w, int x, int y, int z, TileEntitySkull skull) {
        if (w.isRemote || w.difficultySetting == EnumDifficulty.PEACEFUL || skull.func_145904_a() != 1) {
            return false;
        }
        for (int rotation = 0; rotation < 12; rotation++) {
            for (int offset = 0; offset < 3; offset++) {
                if (!matchPattern(PATTERN_BASE, w, x, y, z, offset, rotation)) {
                    continue;
                }
                int[] f = FORWARD[rotation / 4];
                int[] u = PERPENDICULAR[rotation / 4][rotation % 4];
                int k = offset - 1;
                int ox = x - k * f[0] - 2 * u[0];
                int oy = y - k * f[1] - 2 * u[1];
                int oz = z - k * f[2] - 2 * u[2];
                summon(w, ox, oy, oz, u, f);
                return true;
            }
        }
        return false;
    }

    public static boolean checkWitherSpawnPotential(World w, int x, int y, int z) {
        for (int rotation = 0; rotation < 12; rotation++) {
            for (int offset = 0; offset < 3; offset++) {
                if (matchWitherBody(PATTERN_BASE, w, x, y, z, offset, rotation)) {
                    return true;
                }
            }
        }
        return false;
    }
}
