package me.prum.no_liquid_nether.common.config;

import java.util.Map;
import java.util.Set;

import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Setting;

@ConfigSerializable
public final class NoLiquidsNetherConfig {
    @Setting("features")
    @Comment("Enable or disable individual Nether restrictions.")
    private FeaturesConfig features = new FeaturesConfig();

    @Setting("potions")
    @Comment("Convert a potion to a glass bottle when any of its effects matches the configured form.")
    private PotionsConfig potions = new PotionsConfig();

    @Setting("fish_buckets")
    @Comment("IGNORE leaves fish buckets intact. DRAIN empties them and drops the fish at the holder's location.")
    private FishBucketBehavior fishBuckets = FishBucketBehavior.IGNORE;

    private static final NoLiquidsNetherConfigLoader LOADER = new NoLiquidsNetherConfigLoader();
    private static volatile NoLiquidsNetherConfig current = defaults();

    public NoLiquidsNetherConfig() {
    }

    public static void load() {
        NoLiquidsNetherConfig loaded = LOADER.load();
        loaded.normalize();
        LOADER.save(loaded);
        current = loaded;
    }

    private static NoLiquidsNetherConfig defaults() {
        NoLiquidsNetherConfig config = new NoLiquidsNetherConfig();
        config.normalize();
        return config;
    }

    public void normalize() {
        if (features == null) features = new FeaturesConfig();
        features.normalize();
        if (potions == null) potions = new PotionsConfig();
        potions.normalize();
        if (fishBuckets == null) fishBuckets = FishBucketBehavior.IGNORE;
    }

    private Settings toSettings() {
        return new Settings(
                features.convertWaterBuckets,
                features.removeSnowAndIceItems,
                features.removePlacedSnowAndIce,
                features.evaporateWaterCauldrons,
                Set.copyOf(potions.defaultForms),
                Map.copyOf(potions.effects),
                fishBuckets
        );
    }

    public static Settings settings() {
        return current.toSettings();
    }

    public static boolean convertWaterBuckets() {
        return settings().convertWaterBuckets();
    }

    public static boolean removeSnowAndIceItems() {
        return settings().removeSnowAndIceItems();
    }

    public static boolean removePlacedSnowAndIce() {
        return settings().removePlacedSnowAndIce();
    }

    public static boolean evaporateWaterCauldrons() {
        return settings().evaporateWaterCauldrons();
    }

    public static boolean drainsFishBuckets() {
        return settings().drainsFishBuckets();
    }

    public record Settings(
            boolean convertWaterBuckets,
            boolean removeSnowAndIceItems,
            boolean removePlacedSnowAndIce,
            boolean evaporateWaterCauldrons,
            Set<PotionForm> defaultPotionForms,
            Map<String, Set<PotionForm>> potionEffectForms,
            FishBucketBehavior fishBucketBehavior
    ) {
        public boolean convertsPotionEffect(String effectId, PotionForm form) {
            return potionEffectForms.getOrDefault(effectId, defaultPotionForms).contains(form);
        }

        public boolean drainsFishBuckets() {
            return fishBucketBehavior == FishBucketBehavior.DRAIN;
        }
    }

    public enum PotionForm {
        DRINKABLE,
        SPLASH,
        LINGERING
    }

    public enum FishBucketBehavior {
        IGNORE,
        DRAIN
    }
}
