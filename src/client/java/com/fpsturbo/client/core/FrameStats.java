package com.fpsturbo.client.core;

import java.util.Arrays;

/** Mede os FPS reais a partir do tempo entre frames (alimentado pelo MinecraftMixin). */
public final class FrameStats {
	private static final int CAPACITY = 600;
	private static final long[] FRAME_NANOS = new long[CAPACITY];
	private static int head;
	private static int count;
	private static long lastFrame;
	private static boolean hooked;

	private FrameStats() {
	}

	/** Chamado uma vez por frame. */
	public static void onFrame() {
		long now = System.nanoTime();
		hooked = true;
		if (lastFrame != 0L) {
			long delta = now - lastFrame;
			// Ignora pausas longas (carregamento, alt-tab) para nao distorcer a media.
			if (delta > 0L && delta < 1_000_000_000L) {
				FRAME_NANOS[head] = delta;
				head = (head + 1) % CAPACITY;
				if (count < CAPACITY) {
					count++;
				}
			}
		}
		lastFrame = now;
	}

	public static boolean isHooked() {
		return hooked;
	}

	public static int sampleCount() {
		return count;
	}

	public static void reset() {
		head = 0;
		count = 0;
		lastFrame = 0L;
	}

	/** FPS medio de aproximadamente o ultimo segundo. */
	public static int currentFps() {
		long sum = 0L;
		int frames = 0;
		for (int i = 0; i < count; i++) {
			int index = (head - 1 - i + CAPACITY) % CAPACITY;
			sum += FRAME_NANOS[index];
			frames++;
			if (sum >= 1_000_000_000L) {
				break;
			}
		}
		return toFps(frames, sum);
	}

	/** FPS medio dos ultimos frames guardados (ate 600). */
	public static int averageFps() {
		long sum = 0L;
		for (int i = 0; i < count; i++) {
			sum += FRAME_NANOS[i];
		}
		return toFps(count, sum);
	}

	/** FPS medio dos 1% frames mais lentos ("1% lows"). */
	public static int onePercentLowFps() {
		if (count == 0) {
			return 0;
		}
		long[] copy = Arrays.copyOf(FRAME_NANOS, count);
		Arrays.sort(copy);
		int worst = Math.max(1, count / 100);
		long sum = 0L;
		for (int i = 0; i < worst; i++) {
			sum += copy[count - 1 - i];
		}
		return toFps(worst, sum);
	}

	private static int toFps(int frames, long nanos) {
		if (frames <= 0 || nanos <= 0L) {
			return 0;
		}
		return (int) Math.round(frames * 1_000_000_000.0 / nanos);
	}
}
