package ganymedes01.etfuturum.entities.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.player.EntityPlayer;

import ganymedes01.etfuturum.entities.EntityFox;

/** Attacks whoever has hurt a trusted player, until it gets away or the fox has to swim. */
public class EntityAIFoxDefend extends EntityAITarget {

    private final EntityFox fox;
    private EntityLivingBase attacker;
    private int attackTime;
    private int lastAttackTime;

    public EntityAIFoxDefend(EntityFox fox) {
        super(fox, true);
        this.fox = fox;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (!fox.rollPerTick(0.1F) || fox.isInWater()) return false;
        EntityPlayer player = fox.getTrustedPlayer();
        if (player == null || player.func_142015_aE() == lastAttackTime) return false;

        attacker = player.getAITarget();
        attackTime = player.func_142015_aE();
        return isSuitableTarget(attacker, false) && !fox.trusts(attacker)
            && fox.getDistanceToEntity(attacker) <= getTargetDistance();
    }

    @Override
    public boolean continueExecuting() {
        return super.continueExecuting() && !fox.isInWater();
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        lastAttackTime = attackTime;
        fox.setAttackTarget(attacker);
        fox.playFoxSound("aggro");
    }
}
