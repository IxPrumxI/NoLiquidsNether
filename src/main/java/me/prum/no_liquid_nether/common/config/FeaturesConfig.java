package me.prum.no_liquid_nether.common.config;

import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Setting;

@ConfigSerializable
final class FeaturesConfig {
    @Setting("convert_water_buckets")
    @Comment("Replace water buckets with empty buckets in the Nether.")
    Boolean convertWaterBuckets = true;

    @Setting("remove_snow_and_ice_items")
    @Comment("Remove snow and ice items from player inventories in the Nether.")
    Boolean removeSnowAndIceItems = true;

    @Setting("remove_placed_snow_and_ice")
    @Comment("Remove placed snow and ice blocks in the Nether.")
    Boolean removePlacedSnowAndIce = true;

    @Setting("evaporate_water_cauldrons")
    @Comment("Empty water cauldrons in the Nether.")
    Boolean evaporateWaterCauldrons = true;

    void normalize() {
        if (convertWaterBuckets == null) convertWaterBuckets = true;
        if (removeSnowAndIceItems == null) removeSnowAndIceItems = true;
        if (removePlacedSnowAndIce == null) removePlacedSnowAndIce = true;
        if (evaporateWaterCauldrons == null) evaporateWaterCauldrons = true;
    }
}
