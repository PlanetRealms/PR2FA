package gg.mylittleplanet.two_factor_auth.config;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import gg.mylittleplanet.toolkit.config.sound.ConfigSound;
import gg.mylittleplanet.toolkit.data.DataSavingManager;
import gg.mylittleplanet.toolkit.data.SavingDataMapManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Map;

public class MLPSounds extends SavingDataMapManager<String, ConfigSound> {

    public MLPSounds(@NotNull JavaPlugin plugin, @NotNull DataSavingManager dataSavingManager, @NotNull Gson gson) {
        super(
                plugin,
                dataSavingManager,
                gson,
                new File(plugin.getDataFolder(), "sounds.json"),
                new TypeToken<Map<String, ConfigSound>>() {}.getType(),
                true
        );
    }

    @Override
    public @NotNull ConfigSound get(@NotNull String key) {
        return super.getOrThrow(key, () -> new NullPointerException("Sound with key " + key + " not found"));
    }
}
