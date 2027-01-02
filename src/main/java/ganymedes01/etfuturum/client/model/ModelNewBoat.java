package ganymedes01.etfuturum.client.model;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.entities.EntityNewBoat;

/**
 * Boat or raft. Here x is forward, y down and z left, in pixels. The middle is 6 pixels above the lowest edge.
 */
public class ModelNewBoat extends ModelBase {

    private static final float PIXEL = 0.0625F;
    private static final float HALF_TURN = (float) Math.PI;
    private static final float QUARTER_TURN = HALF_TURN / 2F;

    private final List<ModelRenderer> hull = new ArrayList<>();
    private final ModelRenderer leftPaddle;
    private final ModelRenderer rightPaddle;
    private final ModelRenderer waterPlate;

    public ModelNewBoat(boolean isRaft) {
        textureWidth = 128;
        textureHeight = 64;

        if (isRaft) {
            hull.add(makeFloor(20, 4, 1.9F));
            hull.add(makeFloor(16, 4, 5.9F));
            leftPaddle = makePaddle(0, 24, -4F, true);
            rightPaddle = makePaddle(40, 24, -4F, false);
        } else {
            hull.add(makeFloor(16, 3, 6F));
            hull.add(makeWall(19, 18, -15F, 0F, -QUARTER_TURN)); // stern
            hull.add(makeWall(27, 16, 15F, 0F, QUARTER_TURN)); // bow
            hull.add(makeWall(35, 28, 0F, -9F, HALF_TURN)); // right
            hull.add(makeWall(43, 28, 0F, 9F, 0F)); // left
            leftPaddle = makePaddle(62, 0, -5F, true);
            rightPaddle = makePaddle(62, 20, -5F, false);
        }
        waterPlate = makeFloor(16, 3, 0F);
    }

    /** A flat box, its texture is made for a standing one. */
    private ModelRenderer makeFloor(int width, int height, float bottom) {
        ModelRenderer floor = new ModelRenderer(this, 0, 0);
        floor.addBox(-14F, -width / 2F, 0F, 28, width, height);
        floor.setRotationPoint(0F, bottom, 0F);
        floor.rotateAngleX = QUARTER_TURN;
        return floor;
    }

    private ModelRenderer makeWall(int textureY, int length, float x, float z, float turn) {
        ModelRenderer wall = new ModelRenderer(this, 0, textureY);
        wall.addBox(-length / 2F, -3F, -1F, length, 6, 2);
        wall.setRotationPoint(x, 0F, z);
        wall.rotateAngleY = turn;
        return wall;
    }

    /** Made along z, with the outer end at the front of it. */
    private ModelRenderer makePaddle(int textureX, int textureY, float y, boolean isLeft) {
        ModelRenderer paddle = new ModelRenderer(this, textureX, textureY);
        paddle.addBox(-1F, 0F, -5F, 2, 2, 18);
        paddle.addBox(isLeft ? -1.001F : 0.001F, -3F, 8F, 1, 6, 7); // just outside the shaft, or they flicker
        paddle.setRotationPoint(3F, y, isLeft ? 9F : -9F);
        paddle.rotateAngleZ = (float) Math.toRadians(11.25D);
        return paddle;
    }

    public void render(EntityNewBoat boat, float partialTicks) {
        turnPaddle(leftPaddle, boat.getRowingTime(0, partialTicks), true);
        turnPaddle(rightPaddle, boat.getRowingTime(1, partialTicks), false);
        for (ModelRenderer part : hull) {
            part.render(PIXEL);
        }
        leftPaddle.render(PIXEL);
        rightPaddle.render(PIXEL);
    }

    private static void turnPaddle(ModelRenderer paddle, float stroke, boolean isLeft) {
        float down = 37.5F + 22.5F * MathHelper.sin(stroke);
        float forward = 45F * MathHelper.sin(1F - stroke);
        paddle.rotateAngleX = (float) -Math.toRadians(down);
        paddle.rotateAngleY = (float) Math.toRadians(isLeft ? forward : 180F - forward);
    }

    /** Fills the hull, so that no water is drawn in it. */
    public void renderWaterPlate() {
        waterPlate.render(PIXEL);
    }
}
