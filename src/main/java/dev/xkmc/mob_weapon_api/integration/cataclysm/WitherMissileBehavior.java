package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.BowUseContext;
import dev.xkmc.mob_weapon_api.api.projectile.IBowBehavior;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IWeaponWithCD;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 凋灵突击肩炮：用 BOW 通道（与虚空迫击炮一致）。
 * <p>
 * 之前是 HOLD：HOLD goal 只要武器在手上就一直常驻，冷却期间也占着 MOVE+LOOK，
 * 近战 goal 进不来，表现就是「一直在等冷却」。走 BOW 后由 {@code SmartBowAttackGoal} 管理，
 * 冷却中 {@code hasProjectile()} 返回 false → goal 让位 → 近战 goal 接管。
 * <p>
 * 灾变玩家侧：普通右击 = 凋灵导弹，潜行右击 = 凋灵榴弹。傀儡按距离二选一：远导弹、近榴弹。
 */
public class WitherMissileBehavior implements IBowBehavior, IWeaponWithCD {

	private static final double NEAR = 10;

	@Override
	public boolean hasProjectile(ProjectileWeaponUser user, ItemStack stack) {
		return isValid(user, stack);
	}

	@Override
	public int shootArrow(BowUseContext ctx, float power, ItemStack stack, InteractionHand hand) {
		LivingEntity e = ctx.user();
		LivingEntity target = e instanceof Mob m ? m.getTarget() : null;
		Vec3 dir = ctx.viewVector();
		if (target != null) dir = target.getEyePosition().subtract(e.getEyePosition()).normalize();
		int cd = target != null && e.distanceTo(target) <= NEAR
				? MWCataProxy.shootWitherHowitzer(e, dir)
				: MWCataProxy.shootMissile(e, dir);
		setCD(e, stack, cd);
		return 10;
	}

	@Override
	public int getStandardPullTime(BowUseContext user, ItemStack stack) {
		return 12;
	}

	@Override
	public float getPowerForTime(BowUseContext user, ItemStack stack, int pullTime) {
		return 1;
	}

}
