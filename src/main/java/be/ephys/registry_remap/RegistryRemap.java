package be.ephys.registry_remap;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod(RegistryRemap.MOD_ID)
@Mod.EventBusSubscriber(modid = RegistryRemap.MOD_ID)
public class RegistryRemap {
  public static final String MOD_ID = "registry_remap";
  private static final Logger logger = LogUtils.getLogger();

  public RegistryRemap() {
    Config.initConfig();
  }

  private static Map<String, Map<String, String>> parseMissingMappingConfig(List<String> configList) {
    Map<String, Map<String, String>> registries = new HashMap<>();

    for (String entry : configList) {
      String[] parts = entry.split("\\|");
      if (parts.length != 3) {
        logger.error("Invalid remapping entry: {}", entry);
        continue;
      }

      String registryName = parts[0];
      String[] missingEntries = parts[1].split(" ");
      String replacementEntry = parts[2];

      Map<String, String> missingMap = registries.computeIfAbsent(registryName, k -> new HashMap<>());
      for (String missing : missingEntries) {
        missingMap.put(missing, replacementEntry);
      }
    }

    return registries;
  }

  @SubscribeEvent
  public static void onMissingMapping(MissingMappingsEvent event) {
    System.out.println("MISSING MAPPING" + Config.registryRemap);
    Map<String, Map<String, String>> registriesRemapConfig = parseMissingMappingConfig(Config.registryRemap);

    Map<String, String> registryRemapConfig = registriesRemapConfig.get(event.getRegistry().getRegistryName().toString());
    if (registryRemapConfig == null) {
      System.out.println("no remap config for " + event.getRegistry().getRegistryName() + " in " + registriesRemapConfig.keySet());
      return;
    }

    ResourceKey<? extends Registry<Object>> key = (ResourceKey<? extends Registry<Object>>) event.getKey();

    for (MissingMappingsEvent.Mapping<Object> mapping : event.getAllMappings(key)) {
      ResourceLocation missingKey = mapping.getKey();

      String replacementKeyString = registryRemapConfig.get(missingKey.toString());
      if (replacementKeyString == null) {
        continue;
      }

      ResourceLocation replacementKey = ResourceLocation.parse(replacementKeyString);

      mapping.remap(event.getRegistry().getValue(replacementKey));

      logger.info("Remapped missing registry entry {} to {}", missingKey, replacementKey);
    }
  }
}

