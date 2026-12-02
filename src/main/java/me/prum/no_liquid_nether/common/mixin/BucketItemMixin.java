package me.prum.no_liquid_nether.common.mixin;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if minecraft: >=26.2 {
import net.minecraft.world.entity.LivingEntity;
//?}
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
    @Inject(method = "emptyContents", at = @At("HEAD"), require = 0)
    private void noLiquidNether$trackFishBucketPlacement(
            //? if minecraft: >=1.21.6 {
            LivingEntity user, Level level, BlockPos pos, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> cir
            //?} else {
            /*Player user, Level level, BlockPos pos, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> cir
            *///?}
    ) {
        //? if minecraft: >=1.21.6 {
        if (!(user instanceof Player)) return;
        //?}
        Player player = (Player) user;
        if (!NoLiquidsNetherCommon.isNether(level)
                || NoLiquidsNetherCommon.isClientSide(level)
                || (!NoLiquidsNetherCommon.isFishBucket(player.getMainHandItem())
                && !NoLiquidsNetherCommon.isFishBucket(player.getOffhandItem()))) {
            return;
        }

        NoLiquidsNetherCommon.beginFishBucketRelease(pos);
    }

    @Inject(method = "emptyContents", at = @At("RETURN"), require = 0)
    private void noLiquidNether$clearFailedFishBucketPlacement(
            //? if minecraft: >=1.21.6 {
            LivingEntity user, Level level, BlockPos pos, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> cir
            //?} else {
            /*Player user, Level level, BlockPos pos, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> cir
            *///?}
    ) {
        if (!cir.getReturnValue()) {
            NoLiquidsNetherCommon.cancelFishBucketRelease(pos);
        }
    }
}
