package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IHoldWeaponBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 壁垒护手：蓄力 20t 后灼烧并推开周围生物。 */
public class BulwarkBehavior implements IHoldWeaponBehavior {

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return 5;
	}

	@Override
	public int holdTime(LivingEntity user, ItemStack stack) {
		return 20;
	}

	/** 蓄力期间也出环形火焰粒子，与玩家侧 onUseTick 的观感一致。 */
	@Override
	public void tickUsing(ProjectileWeaponUser user, ItemStack stack, int time) {
		if (time % 10 == 0) MWCataProxy.bulwarkParticles(user.user());
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		int cd = MWCataProxy.bulwarkBurst(user.user());
		setCD(user.user(), stack, cd);
		return cd;
	}


	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
