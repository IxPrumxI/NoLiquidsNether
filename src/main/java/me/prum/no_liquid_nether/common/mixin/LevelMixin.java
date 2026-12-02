package me.prum.no_liquid_nether.common.mixin;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {
    //? if minecraft: >= 26.3 {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private void noLiquidNether$applyNetherBlockRulesWithRecursionLimit(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
    //? } else {
    /*@Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z", at = @At("RETURN"))
    private void noLiquidNether$applyNetherBlockRules(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<Boolean> cir) {
    *///? }
        if (cir.getReturnValue()) {
            NoLiquidsNetherCommon.onBlockStateSet((Level) (Object) this, pos, state);
        }
    }
}
