package me.prum.no_liquid_nether.fabric.mixin;

//? if fabric {
import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import me.prum.no_liquid_nether.common.config.NoLiquidsNetherConfig;
import net.minecraft.world.InteractionHand;
//? if minecraft: >=1.21.9 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResult;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketItemUseMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    //? if minecraft: >=1.21.9 {
    private void noLiquidNether$preventRestrictedBucketUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack held = player.getItemInHand(hand);
        if (!NoLiquidsNetherCommon.isNether(level)) return;
        if (NoLiquidsNetherConfig.convertWaterBuckets() && held.is(Items.WATER_BUCKET)) {
            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
    //?} else {
    /*private void noLiquidNether$preventRestrictedBucketUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack held = player.getItemInHand(hand);
        if (!NoLiquidsNetherCommon.isNether(level)) return;
        if (NoLiquidsNetherConfig.convertWaterBuckets() && held.is(Items.WATER_BUCKET)) {
            ItemStack bucket = new ItemStack(Items.BUCKET);
            player.setItemInHand(hand, bucket);
            InteractionResult result = InteractionResult.SUCCESS;

            //? if minecraft: >1.21.1
            if (!NoLiquidsNetherCommon.isClientSide(level)) result = InteractionResult.SUCCESS_SERVER;

            cir.setReturnValue(result);
        }
    }
    *///?}
}
//?}
