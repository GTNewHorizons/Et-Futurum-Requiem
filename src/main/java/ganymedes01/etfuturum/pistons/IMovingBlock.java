package ganymedes01.etfuturum.pistons;

/** A block that a piston is moving, so a TileEntityPiston. */
public interface IMovingBlock {

    void etfu$setGroupEntities(PistonGroupEntities entities);

    boolean etfu$isInGroup();
}
