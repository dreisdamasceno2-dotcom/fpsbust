package com.fpsturbo.client.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Acesso generico as opcoes de video do Minecraft.
 * Os tipos (inteiro, decimal, ligado/desligado, lista) sao detectados em tempo de execucao,
 * entao uma mudanca de tipo numa versao futura nao quebra a compilacao nem derruba o jogo.
 */
public final class VideoOptions {
	private static final Logger LOGGER = LoggerFactory.getLogger("fpsturbo");

	public record Def(String id, Function<Options, OptionInstance<?>> accessor, Object[] steps) {
	}

	public static final List<Def> DEFS = List.of(
			def("renderDistance", o -> o.renderDistance(), 2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32),
			def("simulationDistance", o -> o.simulationDistance(), 5, 6, 8, 10, 12, 16, 24, 32),
			def("entityDistance", o -> o.entityDistanceScaling(), 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 4.0, 5.0),
			def("framerateLimit", o -> o.framerateLimit(), 30, 60, 90, 120, 140, 160, 200, 240, 260),
			def("vsync", o -> o.enableVsync()),
			def("particles", o -> o.particles()),
			def("clouds", o -> o.cloudStatus()),
			def("entityShadows", o -> o.entityShadows()),
			def("ambientOcclusion", o -> o.ambientOcclusion()),
			def("biomeBlend", o -> o.biomeBlendRadius(), 0, 1, 2, 3, 5, 7),
			def("mipmaps", o -> o.mipmapLevels(), 0, 1, 2, 3, 4),
			def("leaves", o -> o.cutoutLeaves()),
			def("transparency", o -> o.improvedTransparency()),
			def("vignette", o -> o.vignette())
	);

	private VideoOptions() {
	}

	private static Def def(String id, Function<Options, OptionInstance<?>> accessor, Object... steps) {
		return new Def(id, accessor, steps);
	}

	public static Def byId(String id) {
		for (Def def : DEFS) {
			if (def.id().equals(id)) {
				return def;
			}
		}
		return null;
	}

	private static OptionInstance<?> instance(Def def) {
		return def.accessor().apply(Minecraft.getInstance().options);
	}

	/** Valor atual da opcao (ou null se nao foi possivel ler). */
	public static Object get(Def def) {
		try {
			return instance(def).get();
		} catch (Throwable t) {
			return null;
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static boolean set(Def def, Object value) {
		try {
			OptionInstance raw = instance(def);
			raw.set(value);
			return true;
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel alterar a opcao {}", def.id(), t);
			return false;
		}
	}

	/** Avanca a opcao para o proximo valor da lista e salva o options.txt. */
	public static boolean cycle(Def def) {
		try {
			Object next = nextValue(def, get(def));
			if (next == null) {
				return false;
			}
			boolean ok = set(def, next);
			if (ok) {
				Minecraft.getInstance().options.save();
			}
			return ok;
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel avancar a opcao {}", def.id(), t);
			return false;
		}
	}

	private static Object nextValue(Def def, Object current) {
		if (current instanceof Boolean flag) {
			return !flag;
		}
		if (current instanceof Enum<?> constant) {
			Object[] all = constant.getDeclaringClass().getEnumConstants();
			return all[(constant.ordinal() + 1) % all.length];
		}
		Object[] steps = def.steps();
		if (steps.length == 0) {
			return null;
		}
		if (current instanceof Integer number) {
			for (Object step : steps) {
				if (((Number) step).intValue() > number) {
					return Integer.valueOf(((Number) step).intValue());
				}
			}
			return Integer.valueOf(((Number) steps[0]).intValue());
		}
		if (current instanceof Double number) {
			for (Object step : steps) {
				if (((Number) step).doubleValue() > number + 1.0E-6) {
					return Double.valueOf(((Number) step).doubleValue());
				}
			}
			return Double.valueOf(((Number) steps[0]).doubleValue());
		}
		return null;
	}

	/** Texto do valor atual, ja traduzido, para mostrar no botao. */
	public static String valueText(Def def) {
		Object value = get(def);
		if (value == null) {
			return "?";
		}
		if (value instanceof Boolean flag) {
			return Lang.t(flag ? "fpsturbo.on" : "fpsturbo.off");
		}
		if (value instanceof Enum<?> constant) {
			String key = "fpsturbo.enum." + constant.name().toLowerCase(Locale.ROOT);
			String text = Lang.t(key);
			return text.equals(key) ? constant.name() : text;
		}
		if (value instanceof Integer number) {
			if (def.id().equals("framerateLimit") && number >= 260) {
				return Lang.t("fpsturbo.unlimited");
			}
			if (def.id().equals("renderDistance") || def.id().equals("simulationDistance")) {
				return number + " " + Lang.t("fpsturbo.chunks");
			}
			return String.valueOf(number);
		}
		if (value instanceof Double number) {
			return Math.round(number * 100.0) + "%";
		}
		return String.valueOf(value);
	}

	// ---- backup / restauracao (usado pelos presets) ----

	public static String encode(Object value) {
		if (value instanceof Boolean flag) {
			return "b:" + flag;
		}
		if (value instanceof Integer number) {
			return "i:" + number;
		}
		if (value instanceof Double number) {
			return "d:" + number;
		}
		if (value instanceof Enum<?> constant) {
			return "e:" + constant.name();
		}
		return null;
	}

	public static Object decode(Def def, String text) {
		if (text == null || text.length() < 3) {
			return null;
		}
		String body = text.substring(2);
		try {
			switch (text.charAt(0)) {
				case 'b':
					return Boolean.valueOf(body);
				case 'i':
					return Integer.valueOf(body);
				case 'd':
					return Double.valueOf(body);
				case 'e':
					return enumByName(def, body);
				default:
					return null;
			}
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Procura a constante de um enum pelo nome, usando o tipo do valor atual da opcao. */
	public static Object enumByName(Def def, String name) {
		Object current = get(def);
		if (current instanceof Enum<?> constant) {
			for (Object candidate : constant.getDeclaringClass().getEnumConstants()) {
				if (((Enum<?>) candidate).name().equals(name)) {
					return candidate;
				}
			}
		}
		return null;
	}
}
