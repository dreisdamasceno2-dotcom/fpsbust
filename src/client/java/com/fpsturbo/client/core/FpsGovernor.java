package com.fpsturbo.client.core;

import com.fpsturbo.client.config.TurboConfig;
import net.minecraft.client.Minecraft;

/**
 * "FPS dinamico": se o FPS fica abaixo da meta, diminui a distancia de renderizacao aos poucos;
 * se sobra folga, aumenta de volta (sempre dentro do minimo e do maximo escolhidos).
 */
public final class FpsGovernor {
	private static int ticksInWorld;
	private static int ticksSinceChange;
	private static int increaseBlockedTicks;

	private FpsGovernor() {
	}

	/** Chamado 20 vezes por segundo. */
	public static void tick(Minecraft client) {
		if (client.level == null) {
			ticksInWorld = 0;
			ticksSinceChange = 0;
			return;
		}
		ticksInWorld++;
		ticksSinceChange++;
		if (increaseBlockedTicks > 0) {
			increaseBlockedTicks--;
		}

		TurboConfig config = TurboConfig.get();
		if (!config.governorEnabled || !FrameStats.isHooked()) {
			return;
		}
		// Nao mexe enquanto houver um menu aberto, logo apos entrar no mundo ou logo apos um ajuste.
		if (client.gui.screen() != null || ticksInWorld < 400 || ticksSinceChange < 240) {
			return;
		}
		if (FrameStats.sampleCount() < 150) {
			return;
		}

		VideoOptions.Def renderDistance = VideoOptions.byId("renderDistance");
		if (!(VideoOptions.get(renderDistance) instanceof Integer current)) {
			return;
		}

		int fps = FrameStats.averageFps();
		int target = config.governorTargetFps;
		int min = config.governorMinRenderDistance;
		int max = Math.max(min, config.governorMaxRenderDistance);

		int cap = 260;
		if (VideoOptions.get(VideoOptions.byId("framerateLimit")) instanceof Integer limit) {
			cap = limit;
		}
		// Se o FPS esta travado no limite escolhido (e o limite ja atende a meta), tambem ha folga.
		boolean cappedWithHeadroom = cap < 260 && cap >= target && fps >= cap * 0.97;

		int next = current;
		if (fps < target * 0.90 && current > min) {
			next = Math.max(min, fps < target * 0.60 ? current - 2 : current - 1);
			increaseBlockedTicks = 1200;
		} else if ((fps >= target * 1.25 || cappedWithHeadroom) && current < max && increaseBlockedTicks == 0) {
			next = Math.min(max, current + 1);
		}
		if (current > max) {
			next = max;
		}

		if (next != current && VideoOptions.set(renderDistance, next)) {
			ticksSinceChange = 0;
			FrameStats.reset();
		}
	}
}
