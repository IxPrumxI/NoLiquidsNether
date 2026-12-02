//? if forge {
/*package me.prum.no_liquid_nether.forge.mixin;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import me.prum.no_liquid_nether.common.config.NoLiquidsNetherConfig;
import net.minecraft.world.InteractionHand;
//? if minecraft: <26.1 {

/^import net.minecraft.world.InteractionResultHolder;

^///?}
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
    //? if minecraft: <26.1 {
    /^@Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void noLiquidNether$preventRestrictedBucketUse(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack held = player.getItemInHand(hand);
        if (!NoLiquidsNetherCommon.isNether(level)) return;
        if (NoLiquidsNetherConfig.convertWaterBuckets() && held.is(Items.WATER_BUCKET)) {
            ItemStack bucket = new ItemStack(Items.BUCKET);
            player.setItemInHand(hand, bucket);
            cir.setReturnValue(InteractionResultHolder.sidedSuccess(bucket, level.isClientSide));
        }
    }
    ^///?}
}
*///?}
