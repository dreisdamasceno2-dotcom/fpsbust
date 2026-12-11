package com.fpsturbo.client.mixin;

import com.fpsturbo.client.config.TurboConfig;
import com.fpsturbo.client.core.WindowState;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Limita o FPS quando a janela do jogo perde o foco (economiza GPU, CPU, bateria e calor). */
@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
	@Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true, require = 0)
	private void fpsturbo$limitWhenUnfocused(CallbackInfoReturnable<Integer> callbackInfo) {
		TurboConfig config = TurboConfig.get();
		if (config.limitWhenUnfocused && !WindowState.isFocused()) {
			callbackInfo.setReturnValue(Math.max(1, config.unfocusedFps));
		}
	}
}
