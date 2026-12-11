package com.fpsturbo.client.core;

import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLVideo;

/** Informa se a janela do jogo esta em foco (o Minecraft 26.x usa SDL). */
public final class WindowState {
	private static boolean broken;

	private WindowState() {
	}

	public static boolean isFocused() {
		if (broken) {
			return true;
		}
		try {
			long handle = Minecraft.getInstance().getWindow().handle();
			long flags = SDLVideo.SDL_GetWindowFlags(handle);
			return (flags & SDLVideo.SDL_WINDOW_INPUT_FOCUS) != 0L;
		} catch (Throwable t) {
			// Se algo mudar numa versao futura, nunca derruba o jogo: apenas desliga a checagem.
			broken = true;
			return true;
		}
	}
}
