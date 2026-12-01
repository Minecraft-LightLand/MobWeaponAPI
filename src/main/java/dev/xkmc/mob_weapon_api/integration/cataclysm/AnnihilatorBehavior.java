package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 歼灭战锤：双持长按 40t 后砸地，6 格内 2 倍攻击力。 */
public class AnnihilatorBehavior extends DualWieldHoldBehavior {

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return 4;
	}

	@Override
	public int holdTime(LivingEntity user, ItemStack stack) {
		return 40;
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		int cd = MWCataProxy.annihilatorSlam(user.user());
		setCD(user.user(), stack, cd);
		return cd;
	}


	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
