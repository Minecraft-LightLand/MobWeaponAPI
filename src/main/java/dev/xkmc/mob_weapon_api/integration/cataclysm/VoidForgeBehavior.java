package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IInstantWeaponBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class VoidForgeBehavior implements IInstantWeaponBehavior {

	@Override
	public double range(ProjectileWeaponUser user, ItemStack stack) {
		return 7;
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target) {
		int cd = MWCataProxy.spawnVoidFangs(user.user(), target.position().subtract(user.user().position()).normalize());
		setCD(user.user(), stack, cd);
		return 20;
	}



	/**
	 * 纯技能型武器：近战不会挥砍。返回 {@code false} 让 INSTANT goal 在近战距离内
	 * 也继续出招，而不是让位给一个根本用不了这把武器的近战 goal。
	 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
