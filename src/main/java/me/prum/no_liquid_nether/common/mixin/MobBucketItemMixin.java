package me.prum.no_liquid_nether.common.mixin;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.minecraft.core.BlockPos;
//? if >=26.2 {
import net.minecraft.world.entity.LivingEntity;
//?} else {
/*import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
*///?}
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobBucketItem.class)
public abstract class MobBucketItemMixin {
    @Inject(method = "checkExtraContent", at = @At("TAIL"), require = 0)

    private void noLiquidNether$evaporateFishBucketWater(
            //? if minecraft: >=1.21.6 {
            LivingEntity player,
            //?} else {
            /*Player player,
            *///?}
            Level level,
            net.minecraft.world.item.ItemStack stack,
            BlockPos pos,
            CallbackInfo info
    ) {
        NoLiquidsNetherCommon.finishFishBucketRelease(level, pos);
    }
}
