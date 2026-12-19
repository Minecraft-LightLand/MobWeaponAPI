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
 * 原版 {@code damage(LivingEntity)}：
 * <pre>
 * LivingEntity caster = getOwner();
 * if (caster == null) {
 *     hit.hurt(damageSources().wither(), 3);              // 无差别伤害
 * } else if (!caster.isAlliedTo(hit) &amp;&amp; !hit.isAlliedTo(caster)) {
 *     hit.hurt(damageSources().indirectMagic(this, caster), 3);
 * }
 * </pre>
 * 傀儡放出的烟雾有两个坑：
 * <ul>
 *   <li>烟雾的 owner 记的是傀儡 UUID。玩家重进游戏、傀儡被收回物品栏或重新召唤后，
 *       该 UUID 查不到实体，{@code getOwner()} 返回 {@code null}，走无差别分支，
 *       把主人和友军一起打；</li>
 *   <li>{@code hit.isAlliedTo(caster)} 在「玩家 → 傀儡」方向恒为 false
 *       （vanilla 只比 scoreboard team），只有傀儡到玩家那一侧有效。</li>
 * </ul>
 * <p>
 * 这里在 {@code damage} 的 HEAD 拦下：owner 是傀儡时用 {@code canAttack} 判定
 * （叠了 GOLEM_FRIENDLY tag、targetFilter、敌对阵营豁免等一整套规则）；
 * owner 查不到时直接取消，避免无差别伤害误伤友军。
 * <p>
 * 放在 mux 而不是 ModularGolems：它只依赖灾变实体本身，
 * 属于「对灾变行为的收敛修正」，与傀儡的具体实现无关。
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
