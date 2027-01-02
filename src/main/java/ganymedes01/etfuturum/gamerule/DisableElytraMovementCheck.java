package ganymedes01.etfuturum.gamerule;

import net.minecraft.world.World;

public class DisableElytraMovementCheck {

    public static final String GAMERULE_NAME = "disableElytraMovementCheck";
    public static final String DEFAULT_VALUE = "false";

    public static void registerGamerule(World world) {
        if (!world.isRemote && !world.getGameRules()
            .hasRule(GAMERULE_NAME)) {
            world.getGameRules()
                .addGameRule(GAMERULE_NAME, DEFAULT_VALUE);
        }
    }
}
