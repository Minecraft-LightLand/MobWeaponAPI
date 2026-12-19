package dev.xkmc.cataclysm_mux_0316.mixin;

import com.github.L_Ender.cataclysm.entity.projectile.Tidal_Tentacle_Entity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 潮汐利爪的触手在「施放者消失」后会永远留在世界里。
 * <p>
 * {@code Tidal_Tentacle_Entity#tick} 里所有「开始收回」的分支都要求
 * {@code creator instanceof LivingEntity}：
 * <ul>
 *   <li>{@code creator} 为 null 时整段朝向/追踪逻辑被跳过；</li>
 *   <li>{@code hasChained} 分支的条件也是 {@code creator instanceof LivingEntity && progress >= MAX}。</li>
 * </ul>
 * 而 {@code getCreatorEntity()} 是按 UUID 在 {@code ServerLevel} 里查实体，
 * 傀儡被收回（实体移除）后立刻返回 null —— 于是 {@code setRetracting(true)} 永远不会被调用，
 * 触手停在完全伸展状态直到重新召唤出同 UUID 的傀儡。
 * <p>
 * 这里在 tick 开头补一条兜底：施放者不存在或已死亡，直接进入收回流程，
 * 让它按原有动画缩回并 {@code kill()}。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.projectile.Tidal_Tentacle_Entity")
public abstract class TidalTentacleOrphanMixin extends Entity {

	public TidalTentacleOrphanMixin(EntityType<?> type, Level level) {
		super(type, level);
	}


	/**
	 * {@code updateLastTendon} 里有一句
	 * {@code level().getPlayerByUUID(getCreatorEntityUUID())}，而
	 * {@code EntityGetter#getPlayerByUUID} 直接调 {@code uuid.equals(...)}：
	 * UUID 为 null 时抛 NPE，把整个服务器 tick 崩掉。
	 * <p>
	 * 施放者被移除后 {@code getCreatorEntity()} 返回 null、UUID 也可能为空，
	 * 收回流程正好会走到这里，所以在这里先兜一层：UUID 为空就别查了，直接收回。
	 */
	@Inject(method = "updateLastTendon", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void cataclysm_mux_0316$guardNullUuid(Tidal_Tentacle_Entity segment, CallbackInfo ci) {
		Tidal_Tentacle_Entity self = (Tidal_Tentacle_Entity) (Object) this;
		if (self.level().isClientSide) return;
		if (self.getCreatorEntityUUID() != null) return;
		self.kill();
		ci.cancel();
	}

	@Inject(method = "tick()V", at = @At("HEAD"), require = 0)
	private void cataclysm_mux$retractWhenOrphaned(CallbackInfo ci) {
		Tidal_Tentacle_Entity self = (Tidal_Tentacle_Entity) (Object) this;
		// getCreatorEntity 内部会强转 ServerLevel，客户端调用会抛异常
		if (self.level().isClientSide) return;
		if (self.isRetracting()) return;
		Entity creator = self.getCreatorEntity();
		if (creator == null || !creator.isAlive()) {
			self.setRetracting(true);
		}
	}

}
