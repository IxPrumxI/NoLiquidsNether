package me.prum.no_liquid_nether.common.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Entity.class)
public abstract class EntityMixin {

    //? if minecraft: >=1.21.4 {
    @WrapMethod(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFZ)Z")
    private boolean noLiquidNether$sanitizeInventoryAfterDimensionChange(net.minecraft.server.level.ServerLevel level, double x, double y, double z, java.util.Set relativeMovements, float yRot, float xRot, boolean setCamera, Operation<Boolean> original) {
        net.minecraft.server.level.ServerLevel currentLevel = (net.minecraft.server.level.ServerLevel) ((Entity) (Object) this).level();
        boolean result = original.call(level, x, y, z, relativeMovements, yRot, xRot, setCamera);
        if (result && currentLevel != level) NoLiquidsNetherCommon.onPlayerDimensionChanged((Entity) (Object) this, level);;
        return false;
    }
    //? } elif minecraft: 1.21.1 {
    /*@WrapMethod(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z")
    private boolean noLiquidNether$sanitizeInventoryAfterDimensionChange(net.minecraft.server.level.ServerLevel level, double x, double y, double z, java.util.Set relativeMovements, float yRot, float xRot, Operation<Boolean> original) {
        net.minecraft.server.level.ServerLevel currentLevel = (net.minecraft.server.level.ServerLevel) ((Entity) (Object) this).level();
        boolean result = original.call(level, x, y, z, relativeMovements, yRot, xRot);
        if (result && currentLevel != level) NoLiquidsNetherCommon.onPlayerDimensionChanged((Entity) (Object) this, level);;
        return false;
    }
    *///? } else {
    /*@WrapMethod(method = "changeDimension(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;")
    private Entity noLiquidNether$sanitizeInventoryAfterDimensionChange(net.minecraft.server.level.ServerLevel level, Operation<Entity> original) {
        Entity entity = original.call(level);
        if (entity != null) NoLiquidsNetherCommon.onPlayerDimensionChanged(entity, level);
        return entity;
    }
    *///? }

}
