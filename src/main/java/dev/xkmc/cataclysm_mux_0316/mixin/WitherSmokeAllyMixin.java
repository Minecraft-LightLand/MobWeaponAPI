package dev.xkmc.cataclysm_mux_0316.mixin;

import com.github.L_Ender.cataclysm.entity.effect.Wither_Smoke_Effect_Entity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 凋灵烟雾（{@code Wither_Smoke_Effect_Entity}）的友方过滤。
 * <p>
 * 原版 {@code damage(LivingEntity)}：owner 为 null 时走 {@code damageSources().wither()} 无差别伤害；
 * owner 是傀儡 UUID 但实体已不存在（重进游戏 / 收回 / 重新召唤）时同样返回 null，会误伤主人和友军。
 * 这里在 {@code damage} HEAD 拦下：owner 为空直接取消；owner 是 Mob 时用其 {@code canAttack} 判定。
 * <p>
 * 放 mux：只依赖灾变实体本身，属「对灾变行为的收敛修正」，与傀儡实现无关。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.effect.Wither_Smoke_Effect_Entity")
public class WitherSmokeAllyMixin {

	@Inject(method = "damage", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void mux$skipFriendly(LivingEntity target, CallbackInfo ci) {
		Wither_Smoke_Effect_Entity self = (Wither_Smoke_Effect_Entity) (Object) this;
		if (self.level().isClientSide) return;
		Entity owner = self.getOwner();
		// owner 查不到实体（重进游戏 / 傀儡被收回）时无法判阵营，直接跳过，避免无差别伤害。
		if (owner == null) {
			ci.cancel();
			return;
		}
		if (owner == target) {
			ci.cancel();
			return;
		}
		// owner 是傀儡时用傀儡自己的敌友规则；其它情况交给原版逻辑。
		if (owner instanceof net.minecraft.world.entity.Mob mob && !mob.canAttack(target)) {
			ci.cancel();
		}
	}

}
