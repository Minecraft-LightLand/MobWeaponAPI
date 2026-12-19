package dev.xkmc.cataclysm_mux_0316.mixin;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * 断魂战戟突进的「冲锋环」在服务端是空转的。
 * <p>
 * 灾变把环写死成 {@code RenderRushCapabilityImp#tick} 里的 {@code Level#addParticle}，
 * 而 {@code Level#addParticle} 在 {@code ServerLevel} 上是空实现 —— 玩家侧能看到是因为
 * 玩家自己的 {@code releaseUsing} 也在客户端跑了一遍，把 capability 设上去了；
 * 傀儡这边 capability 只在服务端设置，客户端完全不知道，于是环永远不出现。
 * <p>
 * 这里把那两次 {@code addParticle} 改写成 {@code ServerLevel#sendParticles} 广播，
 * 服务端 tick 也能真正把环画出来（与咒魂傀儡 {@code CloudChargeAttackGoal} 的做法一致）。
 * <p>
 * <b>只写一份（放在 0316 实现分支）</b>：两个实现分支的 jar 会同时加载，同一个 {@code @Redirect}
 * 各写一份会触发 {@code @Redirect conflict}。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.capabilities.RenderRushCapability$RenderRushCapabilityImp")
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
