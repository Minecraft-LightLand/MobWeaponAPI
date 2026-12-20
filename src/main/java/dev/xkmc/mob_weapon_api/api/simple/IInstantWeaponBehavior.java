package dev.xkmc.mob_weapon_api.api.simple;

import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface IInstantWeaponBehavior extends IWeaponWithCD {

	double range(ProjectileWeaponUser user, ItemStack stack);

	int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target);

	/** 近战能否用这把武器真正出招。默认 true；纯技能、不挥砍的武器返回 false。 */
	default boolean canMelee() {
		return true;
	}

}
