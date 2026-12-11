package com.fpsturbo.client.core;

import net.minecraft.network.chat.Component;

/** Atalhos para textos traduzidos (assets/fpsturbo/lang). */
public final class Lang {
	private Lang() {
	}

	public static String t(String key) {
		return Component.translatable(key).getString();
	}

	public static Component c(String key) {
		return Component.translatable(key);
	}
}
