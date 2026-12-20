package dev.xkmc.mob_weapon_api.api.simple;

import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface IHoldWeaponBehavior extends IWeaponWithCD {

	default boolean infiniteUse(LivingEntity user, ItemStack stack) {
		return false;
	}

	double range(LivingEntity user, ItemStack stack);

	int holdTime(LivingEntity user, ItemStack stack);

	int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time);

	default void tickUsing(ProjectileWeaponUser user, ItemStack stack, int time) {

	}

	default boolean canMelee() {
		return true;
	}

	/** 近战距离内是否暂停持续使用、把出手权交回近战 goal。默认 false。 */
	default boolean preferMeleeWhenClose() {
		return false;
	}

	default void startHolding(LivingEntity user, ItemStack stack, InteractionHand hand) {
		user.startUsingItem(hand);
	}

}
