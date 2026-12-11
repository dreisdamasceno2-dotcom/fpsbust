package com.fpsturbo.client.gui;

import com.fpsturbo.client.FpsTurboClient;
import com.fpsturbo.client.config.TurboConfig;
import com.fpsturbo.client.core.FrameStats;
import com.fpsturbo.client.core.IrisBridge;
import com.fpsturbo.client.core.Lang;
import com.fpsturbo.client.core.Presets;
import com.fpsturbo.client.core.VideoOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Tela de configuracoes do FPS Turbo, com abas: Resumo, Video, Otimizacoes e Shaders.
 * Usa so botoes comuns do Minecraft; cada mudanca recria a tela (simples e a prova de erros).
 */
public final class FpsTurboScreen extends Screen {
	public enum Tab {
		OVERVIEW("fpsturbo.tab.overview"),
		VIDEO("fpsturbo.tab.video"),
		OPTIMIZE("fpsturbo.tab.optimize"),
		SHADERS("fpsturbo.tab.shaders");

		private final String key;

		Tab(String key) {
			this.key = key;
		}
	}

	private record Entry(Component label, Component tooltip, Runnable action, boolean enabled) {
	}

	private static final int[] BACKGROUND_FPS_STEPS = {5, 10, 15, 20, 30, 60};
	private static final int[] TARGET_FPS_STEPS = {30, 45, 60, 90, 120, 144, 165, 240};
	private static final int[] MIN_DISTANCE_STEPS = {2, 4, 6, 8, 10, 12};
	private static final int[] MAX_DISTANCE_STEPS = {8, 10, 12, 14, 16, 20, 24, 32};

	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_GRAY = 0xFFAAAAAA;
	private static final int COLOR_GREEN = 0xFF55FF55;
	private static final int COLOR_ORANGE = 0xFFFFAA00;
	private static final int COLOR_YELLOW = 0xFFFFFF55;

	private static String statusMessage = "";

	private final Screen parent;
	private final Tab tab;
	private final int requestedPage;
	private int shownPage;
	private int pageCount = 1;
	private List<String> packs = List.of();

	public FpsTurboScreen(Screen parent) {
		this(parent, Tab.OVERVIEW, 0);
	}

	private FpsTurboScreen(Screen parent, Tab tab, int page) {
		super(Component.translatable("fpsturbo.title"));
		this.parent = parent;
		this.tab = tab;
		this.requestedPage = Math.max(0, page);
	}

	@Override
	protected void init() {
		int cx = this.width / 2;

		// ---- abas ----
		Tab[] tabs = Tab.values();
		int gap = 4;
		int totalWidth = Math.min(this.width - 16, tabs.length * 100 + (tabs.length - 1) * gap);
		int tabWidth = (totalWidth - (tabs.length - 1) * gap) / tabs.length;
		int startX = cx - totalWidth / 2;
		for (int i = 0; i < tabs.length; i++) {
			Tab target = tabs[i];
			Button button = Button.builder(Component.translatable(target.key), btn -> {
						statusMessage = "";
						open(target, 0);
					})
					.pos(startX + i * (tabWidth + gap), 22)
					.size(tabWidth, 20)
					.tooltip(Tooltip.create(Component.translatable(target.key + ".tip")))
					.build();
			button.active = target != this.tab;
			this.addRenderableWidget(button);
		}

		if (this.tab == Tab.SHADERS) {
			this.packs = IrisBridge.listPacks();
		}

		// ---- conteudo da aba (2 colunas, com paginas se nao couber) ----
		List<Entry> entries;
		try {
			entries = buildEntries();
		} catch (Throwable t) {
			logOnce("montar a tela", t);
			entries = new ArrayList<>();
		}
		int columnWidth = Math.min(150, (this.width - 24) / 2 - 4);
		int leftX = cx - columnWidth - 4;
		int rightX = cx + 4;
		int contentTop = 50;
		if (this.tab == Tab.OVERVIEW) {
			contentTop += 44;
		} else if (this.tab == Tab.SHADERS) {
			contentTop += 52;
		}
		int rowHeight = 24;
		int rows = Math.max(1, (this.height - 58 - contentTop) / rowHeight);
		int perPage = rows * 2;
		this.pageCount = Math.max(1, (entries.size() + perPage - 1) / perPage);
		int page = Math.min(this.requestedPage, this.pageCount - 1);
		this.shownPage = page;

		int from = page * perPage;
		int to = Math.min(entries.size(), from + perPage);
		for (int i = from; i < to; i++) {
			Entry entry = entries.get(i);
			int local = i - from;
			int x = (local % 2 == 0) ? leftX : rightX;
			int y = contentTop + (local / 2) * rowHeight;
			Button button = Button.builder(entry.label(), btn -> safe(entry.action()))
					.pos(x, y)
					.size(columnWidth, 20)
					.tooltip(Tooltip.create(entry.tooltip()))
					.build();
			button.active = entry.enabled();
			this.addRenderableWidget(button);
		}

		// ---- paginacao ----
		if (this.pageCount > 1) {
			int pageY = this.height - 52;
			Button previous = Button.builder(Component.literal("<"), btn -> open(this.tab, page - 1))
					.pos(cx - 70, pageY)
					.size(20, 20)
					.tooltip(Tooltip.create(Component.translatable("fpsturbo.page.prev")))
					.build();
			previous.active = page > 0;
			this.addRenderableWidget(previous);

			Button next = Button.builder(Component.literal(">"), btn -> open(this.tab, page + 1))
					.pos(cx + 50, pageY)
					.size(20, 20)
					.tooltip(Tooltip.create(Component.translatable("fpsturbo.page.next")))
					.build();
			next.active = page < this.pageCount - 1;
			this.addRenderableWidget(next);
		}

		// ---- concluido ----
		this.addRenderableWidget(Button.builder(Component.translatable("fpsturbo.done"), btn -> this.onClose())
				.pos(cx - 100, this.height - 28)
				.size(200, 20)
				.tooltip(Tooltip.create(Component.translatable("fpsturbo.done.tip")))
				.build());
	}

	// ------------------------------------------------------------------
	// Conteudo das abas
	// ------------------------------------------------------------------

	private List<Entry> buildEntries() {
		List<Entry> list = new ArrayList<>();
		TurboConfig config = TurboConfig.get();

		switch (this.tab) {
			case OVERVIEW -> {
				list.add(presetEntry(Presets.Preset.MAX_FPS, "fpsturbo.preset.max"));
				list.add(presetEntry(Presets.Preset.BALANCED, "fpsturbo.preset.balanced"));
				list.add(presetEntry(Presets.Preset.QUALITY, "fpsturbo.preset.quality"));
				boolean canUndo = Presets.hasBackup();
				list.add(new Entry(
						Lang.c("fpsturbo.preset.undo"),
						Lang.c(canUndo ? "fpsturbo.preset.undo.tip" : "fpsturbo.preset.undo.none"),
						() -> {
							int restored = Presets.undo();
							statusMessage = Lang.t("fpsturbo.msg.undone") + " (" + restored + ")";
							refresh();
						},
						canUndo));
			}
			case VIDEO -> {
				for (VideoOptions.Def def : VideoOptions.DEFS) {
					String key = "fpsturbo.opt." + def.id();
					list.add(new Entry(
							label(key, VideoOptions.valueText(def)),
							Lang.c(key + ".tip"),
							() -> {
								VideoOptions.cycle(def);
								refresh();
							},
							true));
				}
			}
			case OPTIMIZE -> {
				list.add(toggleEntry("fpsturbo.opt.bgLimit", config.limitWhenUnfocused,
						() -> config.limitWhenUnfocused = !config.limitWhenUnfocused));
				list.add(stepEntry("fpsturbo.opt.bgFps", config.unfocusedFps + " FPS", BACKGROUND_FPS_STEPS,
						config.unfocusedFps, value -> config.unfocusedFps = value, config.limitWhenUnfocused));
				list.add(toggleEntry("fpsturbo.opt.governor", config.governorEnabled,
						() -> config.governorEnabled = !config.governorEnabled));
				list.add(stepEntry("fpsturbo.opt.governorTarget", config.governorTargetFps + " FPS", TARGET_FPS_STEPS,
						config.governorTargetFps, value -> config.governorTargetFps = value, config.governorEnabled));
				list.add(stepEntry("fpsturbo.opt.governorMin", config.governorMinRenderDistance + " " + Lang.t("fpsturbo.chunks"),
						MIN_DISTANCE_STEPS, config.governorMinRenderDistance, value -> {
							config.governorMinRenderDistance = value;
							if (config.governorMaxRenderDistance < value) {
								config.governorMaxRenderDistance = value;
							}
						}, config.governorEnabled));
				list.add(stepEntry("fpsturbo.opt.governorMax", config.governorMaxRenderDistance + " " + Lang.t("fpsturbo.chunks"),
						MAX_DISTANCE_STEPS, config.governorMaxRenderDistance, value -> {
							config.governorMaxRenderDistance = value;
							if (config.governorMinRenderDistance > value) {
								config.governorMinRenderDistance = value;
							}
						}, config.governorEnabled));
			}
			case SHADERS -> {
				boolean iris = IrisBridge.isInstalled();
				list.add(new Entry(
						Lang.c("fpsturbo.shaders.open"),
						Lang.c(iris ? "fpsturbo.shaders.open.tip" : "fpsturbo.shaders.needIris"),
						() -> {
							Screen irisScreen = IrisBridge.createIrisScreen(this);
							if (irisScreen != null) {
								Minecraft.getInstance().gui.setScreen(irisScreen);
							}
						},
						iris));
				String toggleValue = iris ? Lang.t(IrisBridge.shadersEnabled() ? "fpsturbo.on" : "fpsturbo.off") : "-";
				list.add(new Entry(
						label("fpsturbo.shaders.toggle", toggleValue),
						Lang.c(iris ? "fpsturbo.shaders.toggle.tip" : "fpsturbo.shaders.needIris"),
						() -> {
							IrisBridge.setShadersEnabled(!IrisBridge.shadersEnabled());
							refresh();
						},
						iris));
				list.add(new Entry(
						Lang.c("fpsturbo.shaders.folder"),
						Lang.c("fpsturbo.shaders.folder.tip"),
						IrisBridge::openPacksFolder,
						true));
				list.add(new Entry(
						Lang.c("fpsturbo.shaders.get"),
						Lang.c("fpsturbo.shaders.get.tip"),
						IrisBridge::openIrisDownloadPage,
						!iris));
			}
		}
		return list;
	}

	private Entry presetEntry(Presets.Preset preset, String key) {
		return new Entry(
				Lang.c(key),
				Lang.c(key + ".tip"),
				() -> {
					int changed = Presets.apply(preset);
					statusMessage = Lang.t(key) + " - " + Lang.t("fpsturbo.msg.applied") + " (" + changed + ")";
					refresh();
				},
				true);
	}

	private Entry toggleEntry(String key, boolean value, Runnable flip) {
		return new Entry(
				label(key, Lang.t(value ? "fpsturbo.on" : "fpsturbo.off")),
				Lang.c(key + ".tip"),
				() -> changeConfig(flip),
				true);
	}

	private Entry stepEntry(String key, String valueText, int[] steps, int current, IntConsumer setter, boolean enabled) {
		return new Entry(
				label(key, valueText),
				Lang.c(key + ".tip"),
				() -> changeConfig(() -> setter.accept(nextStep(steps, current))),
				enabled);
	}

	private static int nextStep(int[] steps, int current) {
		for (int step : steps) {
			if (step > current) {
				return step;
			}
		}
		return steps[0];
	}

	private static Component label(String key, String value) {
		return Component.literal(Lang.t(key) + ": " + value);
	}

	private static boolean errorLogged;

	private static void logOnce(String where, Throwable t) {
		if (!errorLogged) {
			errorLogged = true;
			FpsTurboClient.LOGGER.warn("Erro na tela do FPS Turbo ({}), ignorado", where, t);
		}
	}

	/** Executa a acao de um botao sem nunca derrubar o jogo. */
	private static void safe(Runnable action) {
		try {
			action.run();
		} catch (Throwable t) {
			logOnce("clique", t);
		}
	}

	private void changeConfig(Runnable change) {
		change.run();
		TurboConfig.save();
		refresh();
	}

	private void refresh() {
		open(this.tab, this.shownPage);
	}

	private void open(Tab target, int page) {
		Minecraft.getInstance().gui.setScreen(new FpsTurboScreen(this.parent, target, page));
	}

	@Override
	public void onClose() {
		TurboConfig.save();
		statusMessage = "";
		Minecraft.getInstance().gui.setScreen(this.parent);
	}

	// ------------------------------------------------------------------
	// Desenho
	// ------------------------------------------------------------------

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		// IMPORTANTE: o proprio jogo ja desenha o fundo (com desfoque) uma vez por frame, antes de chamar este
		// metodo. Chamar extractBackground aqui de novo causa "Can only blur once per frame" e fecha o jogo.
		super.extractRenderState(graphics, mouseX, mouseY, delta);

		try {
			int cx = this.width / 2;
			centered(graphics, Lang.t("fpsturbo.title"), cx, 8, COLOR_WHITE);

			if (this.tab == Tab.OVERVIEW) {
				drawOverview(graphics, cx);
			} else if (this.tab == Tab.SHADERS) {
				drawShaders(graphics, cx);
			}

			if (this.pageCount > 1) {
				String text = Lang.t("fpsturbo.page") + " " + (this.shownPage + 1) + "/" + this.pageCount;
				centered(graphics, text, cx, this.height - 46, COLOR_GRAY);
			}
		} catch (Throwable t) {
			logOnce("desenho", t);
		}
	}

	private void drawOverview(GuiGraphicsExtractor graphics, int cx) {
		int y = 52;
		if (FrameStats.isHooked() && FrameStats.sampleCount() > 0) {
			String stats = Lang.t("fpsturbo.stats.now") + ": " + FrameStats.currentFps()
					+ "   " + Lang.t("fpsturbo.stats.avg") + ": " + FrameStats.averageFps()
					+ "   " + Lang.t("fpsturbo.stats.low") + " 1%: " + FrameStats.onePercentLowFps();
			centered(graphics, stats, cx, y, COLOR_GREEN);
		} else {
			centered(graphics, Lang.t("fpsturbo.stats.unavailable"), cx, y, COLOR_ORANGE);
		}
		centered(graphics, Lang.t("fpsturbo.overview.hint"), cx, y + 14, COLOR_GRAY);
		if (!statusMessage.isEmpty()) {
			centered(graphics, statusMessage, cx, y + 28, COLOR_YELLOW);
		}
	}

	private void drawShaders(GuiGraphicsExtractor graphics, int cx) {
		int y = 52;
		if (IrisBridge.isInstalled()) {
			centered(graphics, Lang.t("fpsturbo.shaders.irisFound"), cx, y, COLOR_GREEN);
		} else {
			centered(graphics, Lang.t("fpsturbo.shaders.irisMissing"), cx, y, COLOR_ORANGE);
		}
		centered(graphics, Lang.t("fpsturbo.shaders.note"), cx, y + 14, COLOR_GRAY);

		String packsLine;
		if (this.packs.isEmpty()) {
			packsLine = Lang.t("fpsturbo.shaders.nopacks");
		} else {
			int shown = Math.min(3, this.packs.size());
			packsLine = Lang.t("fpsturbo.shaders.packs") + ": " + this.packs.size() + " - "
					+ String.join(", ", this.packs.subList(0, shown)) + (this.packs.size() > shown ? "..." : "");
		}
		if (packsLine.length() > 70) {
			packsLine = packsLine.substring(0, 67) + "...";
		}
		centered(graphics, packsLine, cx, y + 28, COLOR_WHITE);
	}

	private void centered(GuiGraphicsExtractor graphics, String text, int cx, int y, int color) {
		int textWidth = this.font.width(Component.literal(text));
		graphics.text(this.font, text, cx - textWidth / 2, y, color);
	}
}
