package dev.xkmc.mob_weapon_api.api.simple;

import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface IInstantWeaponBehavior extends IWeaponWithCD {

	double range(ProjectileWeaponUser user, ItemStack stack);

	int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target);

	/**
	 * 近战能否用这把武器真正出招。
	 * <p>
	 * 默认 {@code true}：绝大多数 INSTANT 武器（潮汐利爪、远古之矛…）同时能挥砍，
	 * 目标进入近战射程后应当让位给近战 goal 去拉扯、放跳斩与冲锋。
	 * <p>
	 * 炼狱锻锤 / 虚空锻锤这类「纯技能、不挥砍」的武器返回 {@code false}：
	 * 近战拿着它们并不出招，无条件让位会让它们一旦接敌就永久哑火。
	 */
	default boolean canMelee() {
		return true;
	}

}
