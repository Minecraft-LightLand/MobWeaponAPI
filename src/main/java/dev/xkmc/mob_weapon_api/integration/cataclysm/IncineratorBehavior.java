package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 炎葬：长按 60t 向前方铺 10 段火焰法阵。
 * 法阵的「蓝焰（soul）」形态跟随腾炎傀儡的状态，与其它 ignis 技能同一判定。
 */
public class IncineratorBehavior implements dev.xkmc.mob_weapon_api.api.simple.IHoldWeaponBehavior {

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return 4;
	}

	@Override
	public int holdTime(LivingEntity user, ItemStack stack) {
		return 60;
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		LivingEntity e = user.user();
		int cd = MWCataProxy.incineratorStrike(e, WeaponStates.isIgnisBlue(e));
		setCD(e, stack, cd);
		return cd;
	}


	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
