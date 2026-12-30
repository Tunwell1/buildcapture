package com.tunwell.buildcapture.client;

import com.tunwell.buildcapture.BuildCapture;
import com.tunwell.buildcapture.capture.CaptureExporter;
import com.tunwell.buildcapture.core.LibraryView;
import com.tunwell.buildcapture.template.TemplateExport;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Local metadata only: shared by local worlds, isolated by address on servers. */
@OnlyIn(Dist.CLIENT)
final class BrowserPreferences {
    static final Set<String> favorites = new TreeSet<>();
    static LibraryView.Sort sort = LibraryView.Sort.NAME;
    static boolean grid = true;
    static boolean favoritesOnly;
    static String folder = "";
    private static Path file;

    private BrowserPreferences() { }

    static void activate() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String context = mc.player.getUUID() + "/" + (mc.getSingleplayerServer() != null ? "local"
                : mc.getCurrentServer() == null ? "unknown" : mc.getCurrentServer().ip);
        Path next = mc.gameDirectory.toPath().resolve("buildcapture_browser")
                .resolve(UUID.nameUUIDFromBytes(context.getBytes(StandardCharsets.UTF_8)) + ".nbt");
        if (next.equals(file)) return;
        reset();
        file = next;
        if (!Files.isRegularFile(file)) return;
        try (InputStream input = Files.newInputStream(file)) {
            CompoundNBT tag = CompressedStreamTools.readCompressed(input);
            if (tag.getInt("version") != 1) throw new IllegalArgumentException("Browser settings version");
            sort = LibraryView.Sort.valueOf(tag.getString("sort"));
            grid = tag.getBoolean("grid");
            favoritesOnly = tag.getBoolean("favoritesOnly");
            folder = tag.getString("folder");
            ListNBT names = tag.getList("favorites", 8);
            for (int i = 0; i < Math.min(4096, names.size()); i++) {
                String name = names.getString(i);
                ResourceLocation id = ResourceLocation.tryParse(name);
                if (name.length() <= 256 && id != null && CaptureExporter.isSafeId(id)) favorites.add(id.toString());
            }
        } catch (Exception exception) {
            reset();
            file = next;
            BuildCapture.LOGGER.warn("Could not read browser settings {}", file, exception);
            notifyFailure();
        }
    }

    static void save() {
        if (file == null) return;
        CompoundNBT tag = new CompoundNBT();
        tag.putInt("version", 1);
        tag.putString("sort", sort.name());
        tag.putBoolean("grid", grid);
        tag.putBoolean("favoritesOnly", favoritesOnly);
        tag.putString("folder", folder);
        ListNBT names = new ListNBT();
        favorites.forEach(name -> names.add(StringNBT.valueOf(name)));
        tag.put("favorites", names);
        if (!TemplateExport.writeNbt(file, tag)) notifyFailure();
    }

    static void reset() {
        favorites.clear();
        sort = LibraryView.Sort.NAME;
        grid = true;
        favoritesOnly = false;
        folder = "";
        file = null;
    }

    private static void notifyFailure() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(new TranslationTextComponent(
                "buildcapture.browser.settings_failed"), false);
    }
}
