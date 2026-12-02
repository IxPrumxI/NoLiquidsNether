package me.prum.no_liquid_nether.common.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

final class NoLiquidsNetherConfigLoader {
    private static final Path FILE = Path.of("config", "no-liquid-nether.yml");

    private final YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
            .path(FILE)
            .commentsEnabled(true)
            .nodeStyle(NodeStyle.BLOCK)
            .indent(4)
            .build();

    NoLiquidsNetherConfig load() {
        try {
            Files.createDirectories(FILE.getParent());
            CommentedConfigurationNode root = loader.load();
            return root.get(NoLiquidsNetherConfig.class, new NoLiquidsNetherConfig());
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load config file " + FILE, exception);
        }
    }

    void save(NoLiquidsNetherConfig config) {
        try {
            Files.createDirectories(FILE.getParent());
            CommentedConfigurationNode root = loader.load();
            root.set(NoLiquidsNetherConfig.class, config);
            loader.save(root);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save config file " + FILE, exception);
        }
    }
}
