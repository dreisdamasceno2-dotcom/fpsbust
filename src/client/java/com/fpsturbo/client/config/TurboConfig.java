package com.fpsturbo.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Configuracao do mod, salva em config/fpsturbo.json. */
public final class TurboConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("fpsturbo");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static TurboConfig instance = new TurboConfig();

	// Limitador de FPS quando a janela perde o foco
	public boolean limitWhenUnfocused = true;
	public int unfocusedFps = 15;

	// FPS dinamico (ajusta a distancia de renderizacao sozinho)
	public boolean governorEnabled = false;
	public int governorTargetFps = 60;
	public int governorMinRenderDistance = 6;
	public int governorMaxRenderDistance = 16;

	// Na primeira vez que voce entra num mundo, o mod aplica o preset "Maximo FPS" sozinho (so uma vez).
	public boolean firstRunDone = false;

	// Backup das opcoes antes do ultimo preset (para "Desfazer")
	public String lastPreset = "";
	public Map<String, String> presetBackup = new LinkedHashMap<>();

	public static TurboConfig get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("fpsturbo.json");
	}

	public static void load() {
		Path file = file();
		if (Files.isRegularFile(file)) {
			try {
				String json = Files.readString(file, StandardCharsets.UTF_8);
				TurboConfig loaded = GSON.fromJson(json, TurboConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				LOGGER.warn("Nao foi possivel ler {} - usando valores padrao", file, e);
			}
		}
		instance.sanitize();
		save();
	}

	public static void save() {
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(instance), StandardCharsets.UTF_8);
		} catch (IOException | RuntimeException e) {
			LOGGER.warn("Nao foi possivel salvar a configuracao", e);
		}
	}

	private void sanitize() {
		unfocusedFps = clamp(unfocusedFps, 1, 240);
		governorTargetFps = clamp(governorTargetFps, 20, 360);
		governorMinRenderDistance = clamp(governorMinRenderDistance, 2, 32);
		governorMaxRenderDistance = clamp(governorMaxRenderDistance, governorMinRenderDistance, 32);
		if (presetBackup == null) {
			presetBackup = new LinkedHashMap<>();
		}
		if (lastPreset == null) {
			lastPreset = "";
		}
	}

	public static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
