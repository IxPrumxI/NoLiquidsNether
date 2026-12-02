package me.prum.no_liquid_nether.common.mixin;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @ModifyVariable(method = "setItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack noLiquidNether$sanitizeAddedStack(ItemStack stack) {
        Inventory inventory = (Inventory) (Object) this;
        return NoLiquidsNetherCommon.sanitizePlayerStack(inventory.player, stack);
    }
}
