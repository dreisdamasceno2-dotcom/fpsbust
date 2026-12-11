package com.fpsturbo.client.core;

import com.mojang.blaze3d.Blaze3D;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Ponte com o Iris (motor de shaders). Tudo e feito por reflexao na API publica do Iris,
 * entao o FPS Turbo funciona normalmente mesmo sem o Iris instalado.
 */
public final class IrisBridge {
	private static final Logger LOGGER = LoggerFactory.getLogger("fpsturbo");
	private static final String API = "net.irisshaders.iris.api.v0.IrisApi";
	private static final String API_CONFIG = "net.irisshaders.iris.api.v0.IrisApiConfig";

	private IrisBridge() {
	}

	public static boolean isInstalled() {
		return FabricLoader.getInstance().isModLoaded("iris");
	}

	private static Object config() throws Exception {
		Class<?> apiClass = Class.forName(API);
		Object api = apiClass.getMethod("getInstance").invoke(null);
		return apiClass.getMethod("getConfig").invoke(api);
	}

	public static boolean shadersEnabled() {
		try {
			Object result = Class.forName(API_CONFIG).getMethod("areShadersEnabled").invoke(config());
			return Boolean.TRUE.equals(result);
		} catch (Throwable t) {
			return false;
		}
	}

	public static void setShadersEnabled(boolean enabled) {
		try {
			Class.forName(API_CONFIG).getMethod("setShadersEnabledAndApply", boolean.class).invoke(config(), enabled);
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel ligar/desligar os shaders pelo Iris", t);
		}
	}

	/** Abre a tela de shaders do proprio Iris. Devolve null se nao foi possivel. */
	public static Screen createIrisScreen(Screen parent) {
		try {
			Class<?> apiClass = Class.forName(API);
			Object api = apiClass.getMethod("getInstance").invoke(null);
			Object screen = apiClass.getMethod("openMainIrisScreenObj", Object.class).invoke(api, parent);
			return screen instanceof Screen result ? result : null;
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel abrir a tela de shaders do Iris", t);
			return null;
		}
	}

	public static Path shaderPacksDir() {
		return FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
	}

	/** Nomes das pastas e arquivos .zip dentro de shaderpacks. */
	public static List<String> listPacks() {
		List<String> names = new ArrayList<>();
		Path dir = shaderPacksDir();
		if (!Files.isDirectory(dir)) {
			return names;
		}
		try (Stream<Path> stream = Files.list(dir)) {
			stream.forEach(path -> {
				String name = path.getFileName().toString();
				if (Files.isDirectory(path) || name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
					names.add(name);
				}
			});
		} catch (IOException e) {
			LOGGER.warn("Nao foi possivel listar a pasta shaderpacks", e);
		}
		Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	public static void openPacksFolder() {
		try {
			Path dir = shaderPacksDir();
			Files.createDirectories(dir);
			Blaze3D.openUri(dir.toUri());
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel abrir a pasta shaderpacks", t);
		}
	}

	public static void openIrisDownloadPage() {
		try {
			Blaze3D.openUri(URI.create("https://modrinth.com/mod/iris"));
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel abrir o navegador", t);
		}
	}
}
