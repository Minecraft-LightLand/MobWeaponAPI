package dev.xkmc.cataclysm_mux_0316.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 断魂战戟突进的「冲锋环」在服务端是空转的。
 * <p>
 * 灾变 1.21 把环写在 {@code RenderRushAttachment#tick} 里的 {@code Level#addParticle}，而
 * {@code ServerLevel#addParticle} 是空实现。傀儡的 attachment 走服务端 tick（由 mux 补 tick），
 * 客户端完全不知道，于是环永远不出现。这里把 {@code tick} 里两处 {@code addParticle} 改写成
 * {@code ServerLevel#sendParticles} 广播。
 * <p>
 * <b>只写一份（放在 0316 实现分支）</b>：两个实现分支的 jar 会同时加载，同一个注入点
 * 各写一份会冲突。目标类在两个灾变版本里同名同结构，一份即可。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.Attachment.RenderRushAttachment")
public class RenderRushRingMixin {

	@WrapOperation(method = "tick()V", require = 0,
			at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
	private void cataclysm_mux_0316$ring1(Level level, ParticleOptions type, double x, double y, double z, double dx, double dy, double dz, Operation<Void> original) {
		if (level instanceof ServerLevel sl) sl.sendParticles(type, x, y, z, 1, 0, 0, 0, 0);
		else original.call(level, type, x, y, z, dx, dy, dz);
	}

	@WrapOperation(method = "tick()V", require = 0,
			at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
	private void cataclysm_mux$ring2(Level level, ParticleOptions type, double x, double y, double z, double dx, double dy, double dz, Operation<Void> original) {
		if (level instanceof ServerLevel sl) sl.sendParticles(type, x, y, z, 1, 0, 0, 0, 0);
		else original.call(level, type, x, y, z, dx, dy, dz);
	}

}
