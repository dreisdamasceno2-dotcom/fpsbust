package com.fpsturbo.client;

import com.fpsturbo.client.config.TurboConfig;
import com.fpsturbo.client.core.FpsGovernor;
import com.fpsturbo.client.core.Presets;
import com.fpsturbo.client.gui.FpsTurboScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FpsTurboClient implements ClientModInitializer {
	public static final String MOD_ID = "fpsturbo";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openKey;
	private static boolean tickErrorLogged;
	private static int ticksInWorld;

	@Override
	public void onInitializeClient() {
		TurboConfig.load();

		// Tecla para abrir a tela de qualquer lugar do jogo (padrao: Shift direito).
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		KeyMapping key = new KeyMapping("key.fpsturbo.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category);
		KeyMappingHelper.registerKeyMapping(key);
		openKey = key;

		ClientTickEvents.END_CLIENT_TICK.register(FpsTurboClient::onTick);
		ScreenEvents.AFTER_INIT.register(FpsTurboClient::onScreenInit);

		LOGGER.info("FPS Turbo carregado.");
	}

	private static void onTick(Minecraft client) {
		try {
			while (openKey.consumeClick()) {
				if (client.gui.screen() == null) {
					client.gui.setScreen(new FpsTurboScreen(null));
				}
			}
			FpsGovernor.tick(client);
			firstRun(client);
		} catch (Throwable t) {
			if (!tickErrorLogged) {
				tickErrorLogged = true;
				LOGGER.warn("Erro no tick do FPS Turbo (sera ignorado)", t);
			}
		}
	}

	/** Na primeira vez que o jogador entra num mundo, aplica o preset Maximo FPS (uma unica vez) e avisa no chat. */
	private static void firstRun(Minecraft client) {
		if (client.level == null || client.player == null) {
			ticksInWorld = 0;
			return;
		}
		ticksInWorld++;
		TurboConfig config = TurboConfig.get();
		if (config.firstRunDone || ticksInWorld < 60) {
			return;
		}
		// Marca antes de aplicar: se algo falhar, nunca tenta de novo em loop.
		config.firstRunDone = true;
		TurboConfig.save();
		int changed = Presets.apply(Presets.Preset.MAX_FPS);
		LOGGER.info("Preset Maximo FPS aplicado na primeira vez ({} opcoes alteradas)", changed);
		client.player.sendSystemMessage(Component.translatable("fpsturbo.msg.welcome"));
	}

	/** Coloca o botao "FPS Turbo..." no canto superior direito das telas Opcoes e Configuracoes de Video. */
	private static void onScreenInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight) {
		if (!(screen instanceof OptionsScreen) && !(screen instanceof VideoSettingsScreen)) {
			return;
		}
		try {
			Screens.getWidgets(screen).add(Button.builder(Component.translatable("fpsturbo.button.open"),
							btn -> client.gui.setScreen(new FpsTurboScreen(screen)))
					.pos(scaledWidth - 106, 6)
					.size(100, 20)
					.tooltip(Tooltip.create(Component.translatable("fpsturbo.button.open.tip")))
					.build());
		} catch (Throwable t) {
			LOGGER.warn("Nao foi possivel adicionar o botao do FPS Turbo nas Opcoes", t);
		}
	}
}
