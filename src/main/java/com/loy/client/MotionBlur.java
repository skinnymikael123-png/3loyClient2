package com.loy.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * Motion Blur. Размытие в движении делается шейдером, а не кодом мода, поэтому модуль работает через Iris:
 * ставит встроенный шейдер-пак (он добавляет только размытие, остальная графика остаётся ванильной),
 * записывает его настройки и пытается включить пак. Если включить автоматически не вышло, пак нужно выбрать
 * вручную: Настройки видео, Шейдеры.
 */
public final class MotionBlur {
    private MotionBlur() {}

    public static final String PACK = "3loyVisuals-MotionBlur.zip";
    private static volatile String message;

    public static String pollMessage() {
        String m = message;
        message = null;
        return m;
    }

    private static boolean irisPresent() { return FabricLoader.getInstance().isModLoaded("iris"); }

    private static Path packDir() { return FabricLoader.getInstance().getGameDir().resolve("shaderpacks"); }

    /** Включить или выключить. Файлы пишутся в фоне, переключение шейдеров идёт в главном потоке игры. */
    public static void apply(boolean enable) {
        Thread t = new Thread(() -> {
            try {
                if (enable) enableNow();
                else disableNow();
            } catch (Throwable e) {
                message = "Motion Blur: ошибка установки";
            }
        }, "3loy-motionblur");
        t.setDaemon(true);
        t.start();
    }

    /** Вызывается после изменения силы или качества: пересохраняет настройки пака и перезагружает шейдеры. */
    public static void onSettingsChanged() {
        if (LoyModule.get("motionblur").enabled) apply(true);
    }

    /** При запуске игры только проверяет, что файлы пака на месте (шейдеры не перезагружает). */
    public static void ensureFiles() {
        Thread t = new Thread(() -> {
            try {
                writeFiles();
            } catch (Throwable ignored) { }
        }, "3loy-motionblur-files");
        t.setDaemon(true);
        t.start();
    }

    private static void writeFiles() throws IOException {
        Path dir = packDir();
        Files.createDirectories(dir);
        Path target = dir.resolve(PACK);
        Path tmp = dir.resolve(PACK + ".part");
        try (InputStream in = MotionBlur.class.getResourceAsStream("/assets/loyclient/shaderpack/" + PACK)) {
            if (in == null) throw new IOException("нет встроенного пака");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);

        LoyModule m = LoyModule.get("motionblur");
        String opts = String.format(Locale.ROOT, "STRENGTH=%.1f\nSAMPLES=%d\n",
                m.s("strength").value, (int) m.s("samples").value);
        Files.writeString(dir.resolve(PACK + ".txt"), opts, StandardCharsets.UTF_8);
    }

    private static void enableNow() throws IOException {
        if (!irisPresent()) {
            message = "Для Motion Blur нужен мод Iris";
            return;
        }
        writeFiles();
        MinecraftClient.getInstance().execute(() -> {
            boolean ok = activate(true);
            message = ok ? "Motion Blur включён" : "Пак установлен. Выбери его в Шейдерах";
        });
    }

    private static void disableNow() {
        if (!irisPresent()) return;
        MinecraftClient.getInstance().execute(() -> {
            try {
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                Object cur = iris.getMethod("getCurrentPackName").invoke(null);
                if (cur != null && PACK.equals(String.valueOf(cur).replace(".zip", "") + ".zip")) {
                    activate(false);
                }
            } catch (Throwable ignored) { }
            message = "Motion Blur выключен";
        });
    }

    /** Включает или выключает шейдеры Iris через рефлексию (классы Iris не обфусцированы). */
    private static boolean activate(boolean on) {
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Object cfg = iris.getMethod("getIrisConfig").invoke(null);
            Class<?> k = cfg.getClass();
            if (on) k.getMethod("setShaderPackName", String.class).invoke(cfg, PACK);
            k.getMethod("setShadersEnabled", boolean.class).invoke(cfg, on);
            try { k.getMethod("save").invoke(cfg); } catch (Throwable ignored) { }
            iris.getMethod("reload").invoke(null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
