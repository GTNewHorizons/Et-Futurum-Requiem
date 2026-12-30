package ganymedes01.etfuturum.entities.ai.path;

/**
 * A mob that {@link FlyingMoveHelper} can keep in the air. It has to tell its client whether it flies, and to call
 * {@link FlyingMoveHelper#afterMove} at the end of moveEntityWithHeading while it does.
 */
public interface FlyingMob {

    /** Flying mobs have no gravity. */
    boolean isFlying();

    void setFlying(boolean flying);
}
