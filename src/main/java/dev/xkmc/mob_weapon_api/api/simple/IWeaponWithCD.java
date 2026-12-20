package dev.xkmc.mob_weapon_api.api.simple;

import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.init.MobWeaponAPI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface IWeaponWithCD {

	default void setCD(LivingEntity user, ItemStack stack, int time) {
		long next = user.level().getGameTime() + time;
		MobWeaponAPI.TIMESTAMP.set(stack, next);
	}

	default boolean isValid(ProjectileWeaponUser user, ItemStack stack) {
		long current = user.user().level().getGameTime();
		return current >= MobWeaponAPI.TIMESTAMP.getOrDefault(stack, 0L);
	}

	/** 这把武器现在还有没有弹药（不涉及冷却）。 */
	default boolean hasAmmo(ProjectileWeaponUser user, ItemStack stack) {
		return true;
	}

	/** 使用这把武器时要不要和敌人保持距离。默认 true；必须贴近的武器返回 false。 */
	default boolean keepDistance() {
		return true;
	}

}
