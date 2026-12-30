package com.kosmoduck.kosmoera.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kosmoduck.kosmoera.KosmoEra;
import com.kosmoduck.kosmoera.story.HeroType;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.EnumMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Официальные скины героев. В 1.19.2 есть только Стив и Алекс, остальные мод берёт из Minecraft 1.19.3:
 * из установленной копии игры или с серверов Mojang (один раз, в папку kosmoera_skins).
 * В сам мод чужие картинки не входят.
 */
public final class HeroSkins {
    private static final Map<HeroType, ResourceLocation> LOADED = new EnumMap<>(HeroType.class);
    private static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final String SOURCE_VERSION = "1.19.3";

    private HeroSkins() {}

    private static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("kosmoera_skins");
    }

    private static boolean bundled(HeroType hero) {
        return hero == HeroType.STEVE || hero == HeroType.ALEX;
    }

    private static String entry(HeroType hero) {
        return "assets/minecraft/textures/entity/player/" + (hero.slim ? "slim/" : "wide/") + hero.id() + ".png";
    }

    /** Сколько скинов ещё не лежит на диске. */
    public static int missing() {
        int n = 0;
        for (HeroType hero : HeroType.values()) {
            if (!bundled(hero) && !Files.isRegularFile(folder().resolve(hero.id() + ".png"))) n++;
        }
        return n;
    }

    /** Вызывается при запуске игры: всё скачивается в фоне. */
    static void prepare() {
        if (missing() == 0) return;
        Path target = folder();
        Path game = Minecraft.getInstance().gameDirectory.toPath();
        Thread worker = new Thread(() -> {
            try {
                Files.createDirectories(target);
                File local = findLocal(game);
                if (local != null) {
                    extract(local, target);
                } else {
                    download(target);
                }
                KosmoEra.LOGGER.info("Hero skins are ready");
            } catch (Exception e) {
                KosmoEra.LOGGER.warn("Could not get hero skins, using Steve and Alex with tunics: {}", e.toString());
            }
        }, "kosmoera-skins");
        worker.setDaemon(true);
        worker.start();
    }

    private static File findLocal(Path game) {
        String appData = System.getenv("APPDATA");
        String home = System.getProperty("user.home");
        Path[] roots = {game, appData == null ? null : Path.of(appData, ".minecraft"), Path.of(home, ".minecraft")};
        for (Path root : roots) {
            if (root == null) continue;
            File[] versions = root.resolve("versions").toFile().listFiles(File::isDirectory);
            if (versions == null) continue;
            for (File version : versions) {
                File[] jars = version.listFiles((dir, name) -> name.endsWith(".jar"));
                if (jars == null) continue;
                for (File jar : jars) {
                    try (ZipFile zip = new ZipFile(jar)) {
                        if (zip.getEntry(entry(HeroType.NOOR)) != null) return jar;
                    } catch (IOException ignored) {
                        // повреждённый файл пропускаем
                    }
                }
            }
        }
        return null;
    }

    private static void download(Path target) throws Exception {
        String versionUrl = null;
        for (JsonElement v : json(MANIFEST).getAsJsonArray("versions")) {
            if (SOURCE_VERSION.equals(v.getAsJsonObject().get("id").getAsString())) {
                versionUrl = v.getAsJsonObject().get("url").getAsString();
            }
        }
        if (versionUrl == null) throw new IOException("version not listed");
        JsonObject client = json(versionUrl).getAsJsonObject("downloads").getAsJsonObject("client");
        Path jar = Files.createTempFile("kosmoera", ".jar");
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-1");
            try (InputStream in = open(client.get("url").getAsString()); var out = Files.newOutputStream(jar)) {
                byte[] buffer = new byte[65536];
                for (int n; (n = in.read(buffer)) > 0; ) {
                    sha.update(buffer, 0, n);
                    out.write(buffer, 0, n);
                }
            }
            String hex = String.format("%040x", new java.math.BigInteger(1, sha.digest()));
            if (!hex.equals(client.get("sha1").getAsString())) throw new IOException("checksum mismatch");
            extract(jar.toFile(), target);
        } finally {
            Files.deleteIfExists(jar);
        }
    }

    private static InputStream open(String url) throws IOException {
        URLConnection connection = new URL(url).openConnection();
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(30_000);
        return connection.getInputStream();
    }

    private static JsonObject json(String url) throws IOException {
        try (InputStream in = open(url)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void extract(File jar, Path target) throws IOException {
        try (ZipFile zip = new ZipFile(jar)) {
            for (HeroType hero : HeroType.values()) {
                if (bundled(hero)) continue;
                ZipEntry e = zip.getEntry(entry(hero));
                if (e == null) continue;
                // сначала во временный файл, чтобы игра не прочитала половину картинки
                Path part = target.resolve(hero.id() + ".part");
                try (InputStream in = zip.getInputStream(e)) {
                    Files.write(part, in.readAllBytes());
                }
                Files.move(part, target.resolve(hero.id() + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static ResourceLocation loaded(HeroType hero) {
        ResourceLocation id = LOADED.get(hero);
        if (id != null) return id;
        Path file = folder().resolve(hero.id() + ".png");
        if (!Files.isRegularFile(file)) return null;
        try (InputStream in = Files.newInputStream(file)) {
            id = KosmoEra.id("skins/" + hero.id());
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(NativeImage.read(in)));
            LOADED.put(hero, id);
            return id;
        } catch (IOException e) {
            return null;
        }
    }

    static ResourceLocation texture(HeroType hero) {
        if (!bundled(hero)) {
            ResourceLocation own = loaded(hero);
            if (own != null) return own;
        }
        return new ResourceLocation(hero.slim ? "textures/entity/alex.png" : "textures/entity/steve.png");
    }

    /** Цветная туника отличает героев, пока их скинов нет. */
    static boolean needsTunic(HeroType hero) {
        return !bundled(hero) && loaded(hero) == null;
    }
}
