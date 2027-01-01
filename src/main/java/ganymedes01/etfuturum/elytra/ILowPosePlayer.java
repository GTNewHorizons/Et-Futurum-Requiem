package ganymedes01.etfuturum.elytra;

/** A player who can be only 0.6 blocks high, with the eyes 0.4 above the feet. */
public interface ILowPosePlayer {

    /** To be called every tick. A player who should not be low any more gets up as soon as there is room. */
    void etfu$updateLowPose(boolean low);

    /** How far the eyes are below their normal height. On the client they get there over a few ticks. */
    float etfu$getEyeDrop(float partialTicks);
}
