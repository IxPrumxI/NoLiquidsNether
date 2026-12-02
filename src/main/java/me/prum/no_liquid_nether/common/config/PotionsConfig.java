package me.prum.no_liquid_nether.common.config;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Setting;

@ConfigSerializable
final class PotionsConfig {
    @Setting("default_forms")
    @Comment("Forms converted for all effects unless overridden below. Valid values: DRINKABLE, SPLASH, LINGERING.")
    Set<NoLiquidsNetherConfig.PotionForm> defaultForms = EnumSet.allOf(NoLiquidsNetherConfig.PotionForm.class);

    @Setting("effects")
    @Comment("Per-effect form overrides keyed by effect ID. Example: minecraft:strength: [DRINKABLE]. An empty list exempts that effect.")
    Map<String, Set<NoLiquidsNetherConfig.PotionForm>> effects = defaultEffects();

    void normalize() {
        if (defaultForms == null) {
            defaultForms = EnumSet.allOf(NoLiquidsNetherConfig.PotionForm.class);
        } else {
            defaultForms = copyForms(defaultForms);
        }
        Map<String, Set<NoLiquidsNetherConfig.PotionForm>> mergedEffects = defaultEffects();
        if (effects != null) {
            effects.forEach((effectId, forms) -> {
                if (effectId != null) {
                    mergedEffects.put(effectId, forms == null ? Set.of() : copyForms(forms));
                }
            });
        }
        effects = mergedEffects;
    }

    private static Map<String, Set<NoLiquidsNetherConfig.PotionForm>> defaultEffects() {
        Map<String, Set<NoLiquidsNetherConfig.PotionForm>> defaults = new LinkedHashMap<>();
        defaults.put("minecraft:fire_resistance", Set.of());
        return defaults;
    }

    private static Set<NoLiquidsNetherConfig.PotionForm> copyForms(Set<NoLiquidsNetherConfig.PotionForm> forms) {
        return forms.isEmpty() ? Set.of() : EnumSet.copyOf(forms);
    }
}
