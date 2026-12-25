package dev.xkmc.mob_weapon_api.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * {@link UseTimeAnimationHandler#rewriteForRender} 的客户端接线：
 * {@code RenderLivingEvent.Pre} 每帧、每个生物渲染前把 {@code UseTime}/{@code PrevUseTime} 对齐一次。
 * 单独放 @OnlyIn(Dist.CLIENT) 类，避免服务端解析 {@code RenderLivingEvent}（客户端专属）。
 */
@OnlyIn(Dist.CLIENT)
public final class ClientUseTimeAnimation {

	public static void register() {
		MinecraftForge.EVENT_BUS.addListener(ClientUseTimeAnimation::onRenderLiving);
	}

	private static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
		UseTimeAnimationHandler.rewriteForRender(event.getEntity());
	}

}
