package ganymedes01.etfuturum.elytra;

public interface IElytraPlayer extends ganymedes01.etfuturum.api.elytra.IElytraPlayer {

    void etfu$setElytraFlying(boolean flying);

    /** How many ticks the glide lasts so far, 0 for a player who does not glide. */
    int etfu$getTicksElytraFlying();

    /** Whether the player was in creative flight at the end of the last tick. */
    boolean etfu$wasCreativeFlying();

    ElytraWings etfu$getElytraWings();
}
