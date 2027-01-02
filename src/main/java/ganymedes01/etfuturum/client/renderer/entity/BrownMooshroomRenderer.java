package ganymedes01.etfuturum.client.renderer.entity;

import net.minecraft.block.Block;
import net.minecraft.client.model.ModelCow;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderMooshroom;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;

public class BrownMooshroomRenderer extends RenderMooshroom {

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/cow/brown_mooshroom.png");

    public BrownMooshroomRenderer() {
        super(new ModelCow(), 0.7F);
        // Vanilla only draws red mushrooms with it, on the back and on the head
        field_147909_c = new RenderBlocks() {

            @Override
            public void renderBlockAsItem(Block block, int meta, float brightness) {
                super.renderBlockAsItem(Blocks.brown_mushroom, meta, brightness);
            }
        };
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityMooshroom entity) {
        return TEXTURE;
    }
}
