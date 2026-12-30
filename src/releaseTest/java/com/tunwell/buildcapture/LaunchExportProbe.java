package com.tunwell.buildcapture;

import com.google.gson.GsonBuilder;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Receives ForgeGradle's fully resolved launch; exports only non-secret development settings. */
public final class LaunchExportProbe {
    public static void main(String[] args) throws Exception {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("main", "net.minecraftforge.userdev.LaunchTesting");
        result.put("classpath", System.getProperty("java.class.path"));
        result.put("jvmArgs", ManagementFactory.getRuntimeMXBean().getInputArguments());
        result.put("args", args);
        Map<String, String> environment = new LinkedHashMap<>();
        for (String key : new String[]{"MOD_CLASSES", "MCP_MAPPINGS", "target", "MCP_VERSION", "MC_VERSION",
                "FORGE_GROUP", "FORGE_VERSION", "assetIndex", "assetDirectory", "nativesDirectory"}) {
            if (System.getenv(key) != null) environment.put(key, System.getenv(key));
        }
        result.put("environment", environment);
        Files.write(Paths.get(System.getProperty("buildcapture.exportLaunch")),
                new GsonBuilder().setPrettyPrinting().create().toJson(result).getBytes(StandardCharsets.UTF_8));
    }
}
