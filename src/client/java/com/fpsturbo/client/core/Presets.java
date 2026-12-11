package com.fpsturbo.client.core;

import com.fpsturbo.client.config.TurboConfig;
import net.minecraft.client.Minecraft;

import java.util.LinkedHashMap;
import java.util.Map;

/** Conjuntos prontos de opcoes de video. Valores em texto sao nomes de constantes de enum. */
public final class Presets {
	public enum Preset {
		MAX_FPS,
		BALANCED,
		QUALITY
	}

	private Presets() {
	}

	public static Map<String, Object> values(Preset preset) {
		Map<String, Object> m = new LinkedHashMap<>();
		switch (preset) {
			case MAX_FPS -> {
				m.put("renderDistance", 8);
				m.put("simulationDistance", 6);
				m.put("entityDistance", 0.5);
				m.put("framerateLimit", 260);
				m.put("vsync", false);
				m.put("particles", "MINIMAL");
				m.put("clouds", "OFF");
				m.put("entityShadows", false);
				m.put("ambientOcclusion", false);
				m.put("biomeBlend", 0);
				m.put("mipmaps", 0);
				m.put("leaves", false);
				m.put("transparency", false);
				m.put("vignette", false);
			}
			case BALANCED -> {
				m.put("renderDistance", 12);
				m.put("simulationDistance", 8);
				m.put("entityDistance", 1.0);
				m.put("particles", "DECREASED");
				m.put("clouds", "FAST");
				m.put("entityShadows", false);
				m.put("ambientOcclusion", true);
				m.put("biomeBlend", 1);
				m.put("mipmaps", 2);
				m.put("leaves", true);
				m.put("transparency", false);
				m.put("vignette", true);
			}
			case QUALITY -> {
				m.put("renderDistance", 16);
				m.put("simulationDistance", 12);
				m.put("entityDistance", 1.0);
				m.put("particles", "ALL");
				m.put("clouds", "FANCY");
				m.put("entityShadows", true);
				m.put("ambientOcclusion", true);
				m.put("biomeBlend", 3);
				m.put("mipmaps", 4);
				m.put("leaves", true);
				m.put("transparency", true);
				m.put("vignette", true);
			}
		}
		return m;
	}

	/** Aplica o preset (guardando um backup) e devolve quantas opcoes foram alteradas. */
	public static int apply(Preset preset) {
		TurboConfig config = TurboConfig.get();
		Map<String, Object> target = values(preset);

		Map<String, String> backup = new LinkedHashMap<>();
		for (String id : target.keySet()) {
			VideoOptions.Def def = VideoOptions.byId(id);
			if (def == null) {
				continue;
			}
			String encoded = VideoOptions.encode(VideoOptions.get(def));
			if (encoded != null) {
				backup.put(id, encoded);
			}
		}

		int changed = 0;
		for (Map.Entry<String, Object> entry : target.entrySet()) {
			VideoOptions.Def def = VideoOptions.byId(entry.getKey());
			if (def == null) {
				continue;
			}
			Object value = entry.getValue();
			if (value instanceof String name) {
				value = VideoOptions.enumByName(def, name);
			}
			if (value != null && VideoOptions.set(def, value)) {
				changed++;
			}
		}

		Minecraft.getInstance().options.save();
		config.presetBackup = backup;
		config.lastPreset = preset.name();
		TurboConfig.save();
		return changed;
	}

	public static boolean hasBackup() {
		Map<String, String> backup = TurboConfig.get().presetBackup;
		return backup != null && !backup.isEmpty();
	}

	/** Restaura as opcoes salvas antes do ultimo preset. */
	public static int undo() {
		TurboConfig config = TurboConfig.get();
		if (!hasBackup()) {
			return 0;
		}
		int restored = 0;
		for (Map.Entry<String, String> entry : config.presetBackup.entrySet()) {
			VideoOptions.Def def = VideoOptions.byId(entry.getKey());
			if (def == null) {
				continue;
			}
			Object value = VideoOptions.decode(def, entry.getValue());
			if (value != null && VideoOptions.set(def, value)) {
				restored++;
			}
		}
		Minecraft.getInstance().options.save();
		config.presetBackup = new LinkedHashMap<>();
		config.lastPreset = "";
		TurboConfig.save();
		return restored;
	}
}
