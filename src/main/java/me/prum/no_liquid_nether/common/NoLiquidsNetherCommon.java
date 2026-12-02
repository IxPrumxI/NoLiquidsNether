package me.prum.no_liquid_nether.common;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

import me.prum.no_liquid_nether.common.config.NoLiquidsNetherConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
//?} else {

/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

*///?}
//? if minecraft: >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
//? if minecraft: >=26.1 {
import net.minecraft.world.item.ItemStackTemplate;
//?}
import net.minecraft.world.item.Items;
//? if <1.20.5 {

/*import net.minecraft.world.item.alchemy.PotionUtils;

*///?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NoLiquidsNetherCommon {
    private static final int MAX_CONTAINER_DEPTH = 64;

    private record StackSanitization(ItemStack stack, boolean changed) {}

    // This logger is used to write text to the console and the log file.
    // It is considered best practice to use your mod id as the logger's name.
    // That way, it's clear which mod wrote info, warnings, and errors.
    public static final Logger LOGGER = LoggerFactory.getLogger("no-liquid-nether");
    public static final String VERSION = /*$ mod_version*/"1.0.0";
    public static final String MINECRAFT = /*$ minecraft*/"26.4-pre-3";
    private static final ThreadLocal<BlockPos> FISH_BUCKET_POS = new ThreadLocal<>();

    public static void init() {
        NoLiquidsNetherConfig.load();
        LOGGER.info("No Liquids Nether initialized");
    }

    public static void onPlayerDimensionChanged(Entity entity, Level level) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (isNether(level)) sanitizeInventory(player);
    }

    public static ItemStack sanitizePlayerStack(LivingEntity player, ItemStack stack) {
        //? if minecraft: >=1.21.9 {
        Level level = player.level();
        //?} else if minecraft: >1.19.4 {
        /*Level level = player.level();
        *///?} else {
        /*if (!(player instanceof ServerPlayer serverPlayer)) return stack;
        Level level = serverPlayer.getLevel();
        *///?}
        if (isClientSide(level) || !isNether(level)) return stack;
        return sanitizeStack(stack, 0, NoLiquidsNetherConfig.settings(), level, player.position()).stack();
    }

    public static void onBlockStateSet(Level level, BlockPos pos, BlockState state) {
        if (isClientSide(level) || !isNether(level)) return;
        if (!level.getBlockState(pos).is(state.getBlock())) return;

        NoLiquidsNetherConfig.Settings settings = NoLiquidsNetherConfig.settings();
        if (settings.convertWaterBuckets() && state.is(Blocks.WATER)) {
            if (!Objects.equals(FISH_BUCKET_POS.get(), pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
            return;
        }

        if (settings.evaporateWaterCauldrons() && state.is(Blocks.WATER_CAULDRON)) {
            level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), 3);
            return;
        }

        if (settings.removePlacedSnowAndIce() && (
                state.is(Blocks.SNOW)
                        || state.is(Blocks.SNOW_BLOCK)
                        || state.is(Blocks.ICE)
                        || state.is(Blocks.FROSTED_ICE)
                        || state.is(Blocks.PACKED_ICE)
                        || state.is(Blocks.BLUE_ICE)
                        || state.is(Blocks.POWDER_SNOW)
        )) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    public static boolean isNether(Level level) {
        return Level.NETHER.equals(level.dimension());
    }

    public static boolean isFishBucket(ItemStack stack) {
        return stack.is(Items.COD_BUCKET)
                || stack.is(Items.SALMON_BUCKET)
                || stack.is(Items.PUFFERFISH_BUCKET)
                || stack.is(Items.TROPICAL_FISH_BUCKET);
    }

    public static void beginFishBucketRelease(BlockPos pos) {
        FISH_BUCKET_POS.set(pos.immutable());
    }

    public static void cancelFishBucketRelease(BlockPos pos) {
        if (Objects.equals(FISH_BUCKET_POS.get(), pos)) {
            FISH_BUCKET_POS.remove();
        }
    }

    public static void finishFishBucketRelease(Level level, BlockPos pos) {
        if (!Objects.equals(FISH_BUCKET_POS.get(), pos)) return;
        if (NoLiquidsNetherConfig.drainsFishBuckets() && level.getBlockState(pos).is(Blocks.WATER)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        FISH_BUCKET_POS.remove();
    }

    private static void sanitizeInventory(ServerPlayer player) {
        NoLiquidsNetherConfig.Settings settings = NoLiquidsNetherConfig.settings();
        //? if minecraft: >=1.21.9 {
        ServerLevel level = player.level();
        //?} else if minecraft: >1.19.4 {
        /*ServerLevel level = (ServerLevel) player.level();
        *///?} else {
        /*ServerLevel level = (ServerLevel) player.getLevel();
        *///?}
        Inventory inventory = player.getInventory();
        sanitizeContainer(inventory, settings, level, player.position());
        sanitizeContainer(player.getEnderChestInventory(), settings, level, player.position());

        AbstractContainerMenu menu = player.containerMenu;
        StackSanitization carried = sanitizeStack(menu.getCarried(), 0, settings, level, player.position());
        if (carried.changed()) menu.setCarried(carried.stack());

        for (int index = 0; index < menu.getItems().size(); index++) {
            var slot = menu.getSlot(index);
            StackSanitization sanitized = sanitizeStack(slot.getItem(), 0, settings, level, player.position());
            if (sanitized.changed()) {
                slot.set(sanitized.stack());
                slot.setChanged();
            }
        }
    }

    private static void sanitizeContainer(
            Container container,
            NoLiquidsNetherConfig.Settings settings,
            Level level,
            net.minecraft.world.phys.Vec3 position
    ) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            StackSanitization sanitized = sanitizeStack(container.getItem(slot), 0, settings, level, position);
            if (sanitized.changed()) container.setItem(slot, sanitized.stack());
        }
    }

    private static StackSanitization sanitizeStack(
            ItemStack stack,
            int depth,
            NoLiquidsNetherConfig.Settings settings,
            Level level,
            net.minecraft.world.phys.Vec3 position
    ) {
        if (stack.isEmpty()) return new StackSanitization(stack, false);

        boolean changed = false;
        if (depth < MAX_CONTAINER_DEPTH) {
            changed = sanitizeNestedContents(stack, depth + 1, settings, level, position);
        }

        if (isConfiguredPotion(stack, settings)) {
            return new StackSanitization(new ItemStack(Items.GLASS_BOTTLE, stack.getCount()), true);
        }
        if (settings.drainsFishBuckets() && isFishBucket(stack)) {
            Item fish = fishForBucket(stack);
            if (fish != null && !isClientSide(level)) {
                ItemEntity fishDrop = new ItemEntity(level, position.x, position.y, position.z,
                        new ItemStack(fish, stack.getCount()));
                fishDrop.setDefaultPickUpDelay();
                level.addFreshEntity(fishDrop);
                return new StackSanitization(new ItemStack(Items.BUCKET, stack.getCount()), true);
            }
        }
        if (settings.convertWaterBuckets() && stack.is(Items.WATER_BUCKET)) {
            return new StackSanitization(new ItemStack(Items.BUCKET, stack.getCount()), true);
        }
        if (settings.removeSnowAndIceItems() && isSnowOrIceItem(stack)) {
            return new StackSanitization(ItemStack.EMPTY, true);
        }
        return new StackSanitization(stack, changed);
    }

    private static boolean sanitizeNestedContents(
            ItemStack stack,
            int depth,
            NoLiquidsNetherConfig.Settings settings,
            Level level,
            net.minecraft.world.phys.Vec3 position
    ) {
        boolean changed = false;
        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock) {
            //? if >=1.20.5 {
            ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
            if (contents != null) {
                NonNullList<ItemStack> slots = NonNullList.withSize(27, ItemStack.EMPTY);
                contents.copyInto(slots);
                for (int slot = 0; slot < slots.size(); slot++) {
                    StackSanitization sanitized = sanitizeStack(slots.get(slot), depth, settings, level, position);
                    if (sanitized.changed()) {
                        slots.set(slot, sanitized.stack());
                        changed = true;
                    }
                }
                if (changed) stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
            }
            //?} else {
            
            /*CompoundTag stackTag = stack.getTag();
            if (stackTag != null && stackTag.contains("BlockEntityTag", Tag.TAG_COMPOUND)) {
                changed |= sanitizeLegacyItemList(stackTag.getCompound("BlockEntityTag"), "Items", depth, settings,
                        level, position);
            }
            
            *///?}
        }

        if (!stack.is(Items.BUNDLE)) return changed;
        //? if >=1.20.5 {
        BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (contents != null) {
            List<ItemStack> items = new ArrayList<>();
            //? if minecraft: >=26.1 {
            for (var template : contents.items()) {
                ItemStack item = template.create();
                StackSanitization sanitized = sanitizeStack(item, depth, settings, level, position);
                if (!sanitized.stack().isEmpty()) items.add(sanitized.stack());
                if (sanitized.changed()) changed = true;
            }
            if (changed) stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items.stream()
                    .map(ItemStackTemplate::fromNonEmptyStack)
                    .toList()));
            //?} else {
            
            /*for (ItemStack item : contents.items()) {
                StackSanitization sanitized = sanitizeStack(item, depth, settings, level, position);
                if (!sanitized.stack().isEmpty()) items.add(sanitized.stack());
                if (sanitized.changed()) changed = true;
            }
            if (changed) stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
            
            *///?}
        }
        //?} else {
        
        /*CompoundTag bundleTag = stack.getTag();
        if (bundleTag != null) changed |= sanitizeLegacyItemList(bundleTag, "Items", depth, settings, level, position);
        
        *///?}
        return changed;
    }

    //? if <1.20.5 {
    
    /*private static boolean sanitizeLegacyItemList(
            CompoundTag parent,
            String key,
            int depth,
            NoLiquidsNetherConfig.Settings settings,
            Level level,
            net.minecraft.world.phys.Vec3 position
    ) {
        if (!parent.contains(key, Tag.TAG_LIST)) return false;

        ListTag items = parent.getList(key, Tag.TAG_COMPOUND);
        ListTag sanitizedItems = new ListTag();
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            CompoundTag serialized = items.getCompound(i);
            StackSanitization sanitized = sanitizeStack(ItemStack.of(serialized), depth, settings, level, position);
            if (sanitized.stack().isEmpty()) {
                changed = true;
                continue;
            }

            CompoundTag updated = sanitized.stack().save(new CompoundTag());
            if (serialized.contains("Slot", Tag.TAG_BYTE)) {
                updated.putByte("Slot", serialized.getByte("Slot"));
            }
            sanitizedItems.add(updated);
            changed |= sanitized.changed();
        }
        if (changed) parent.put(key, sanitizedItems);
        return changed;
    }
    
    *///?}

    private static boolean isConfiguredPotion(
            ItemStack stack,
            NoLiquidsNetherConfig.Settings settings
    ) {
        NoLiquidsNetherConfig.PotionForm form;
        if (stack.is(Items.POTION)) form = NoLiquidsNetherConfig.PotionForm.DRINKABLE;
        else if (stack.is(Items.SPLASH_POTION)) form = NoLiquidsNetherConfig.PotionForm.SPLASH;
        else if (stack.is(Items.LINGERING_POTION)) form = NoLiquidsNetherConfig.PotionForm.LINGERING;
        else return false;

        var potion = getPotion(stack);
        if (potion == null) return false;
        if (potion.getEffects().isEmpty()) {
            // Effectless potions (such as water) can be configured by their potion registry ID.
            return settings.convertsPotionEffect(getRegistryId(potion), form);
        }
        for (var effect : potion.getEffects()) {
            if (settings.convertsPotionEffect(getRegistryId(effect.getEffect()), form)) return true;
        }
        return false;
    }

    private static net.minecraft.world.item.alchemy.Potion getPotion(ItemStack stack) {
        //? if >=1.20.5 {
        var contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null || contents.potion().isEmpty()) return null;
        return contents.potion().orElseThrow().value();
        //?} else {
        
        /*return PotionUtils.getPotion(stack);
        
        *///?}
    }

    private static String getRegistryId(Object value) {
        //? if minecraft: >=1.19.3 {
        var id = value instanceof net.minecraft.world.effect.MobEffect effect
                ? BuiltInRegistries.MOB_EFFECT.getKey(effect)
                : BuiltInRegistries.POTION.getKey((net.minecraft.world.item.alchemy.Potion) value);
        //?} else {
        
        /*var id = value instanceof net.minecraft.world.effect.MobEffect effect
                ? Registry.MOB_EFFECT.getKey(effect)
                : Registry.POTION.getKey((net.minecraft.world.item.alchemy.Potion) value);
        
        *///?}
        return id == null ? "" : id.toString();
    }

    private static Item fishForBucket(ItemStack stack) {
        if (stack.is(Items.COD_BUCKET)) return Items.COD;
        if (stack.is(Items.SALMON_BUCKET)) return Items.SALMON;
        if (stack.is(Items.PUFFERFISH_BUCKET)) return Items.PUFFERFISH;
        if (stack.is(Items.TROPICAL_FISH_BUCKET)) return Items.TROPICAL_FISH;
        return null;
    }

    public static boolean isClientSide(Level level) {
        //? if minecraft: >=26.1 {
        return level.isClientSide();
        //?} else {
        /*return level.isClientSide();
        *///?}
    }

    private static boolean isSnowOrIceItem(ItemStack stack) {
        return stack.is(Items.SNOWBALL)
                || stack.is(Items.SNOW)
                || stack.is(Items.SNOW_BLOCK)
                || stack.is(Items.ICE)
                || stack.is(Items.PACKED_ICE)
                || stack.is(Items.BLUE_ICE)
                || stack.is(Items.POWDER_SNOW_BUCKET);
    }
}
