package com.valkyria.withdraw;

import java.nio.file.*;
import java.io.IOException;
import java.util.Objects;
import org.bukkit.configuration.file.YamlConfiguration;

public final class ValkyriaWithdrawPlugin extends com.mira.withdraw.MiraWithdrawPlugin {
    @Override public void onEnable() {
        Path target = getDataFolder().toPath();
        Path legacy = target.resolveSibling("MiraWithdraw");
        try {
            if (Files.isDirectory(legacy)) {
                Path oldConfig = legacy.resolve("config.yml");
                Path newConfig = target.resolve("config.yml");
                if (!Files.isRegularFile(oldConfig)) throw new IOException("Legacy voucher config missing; restore it before migration");
                var previous = new YamlConfiguration();
                previous.load(oldConfig.toFile());
                String secret = previous.getString("security.signing-secret", "");
                if (secret.isBlank()) throw new IOException("Legacy signing secret missing; verify original voucher data before migration");
                if (Files.exists(newConfig)) {
                    var current = new YamlConfiguration();
                    current.load(newConfig.toFile());
                    if (!Objects.equals(secret, current.getString("security.signing-secret", ""))) {
                        throw new IOException("Conflicting legacy voucher signing secret; restore original configuration before startup");
                    }
                    for (String key : java.util.List.of("items.xp.name", "items.xp.lore", "items.money.name", "items.money.lore")) {
                        if (!Objects.equals(previous.get(key), current.get(key))) throw new IOException("Conflicting voucher item configuration: " + key);
                    }
                }
                try (var paths = Files.walk(legacy)) {
                    for (Path source : paths.toList()) {
                        Path destination = target.resolve(legacy.relativize(source));
                        if (Files.isSymbolicLink(source)) continue;
                        if (Files.isDirectory(source)) Files.createDirectories(destination);
                        else if (Files.isRegularFile(source) && !Files.exists(destination)) {
                            Files.createDirectories(destination.getParent());
                            Files.copy(source, destination);
                        }
                    }
                }
            }
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException ex) {
            getLogger().severe("Legacy voucher migration failed: " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        super.onEnable();
    }
}
