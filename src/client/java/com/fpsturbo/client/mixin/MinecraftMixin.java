package com.fpsturbo.client.mixin;

import com.fpsturbo.client.core.FrameStats;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Conta os frames para medir o FPS real (usado na aba Resumo e no FPS dinamico). */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Inject(method = "renderFrame", at = @At("HEAD"), require = 0)
	private void fpsturbo$onRenderFrame(boolean advanceGameTime, CallbackInfo callbackInfo) {
		FrameStats.onFrame();
	}
}
