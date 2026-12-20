package dev.xkmc.mob_weapon_api.integration.cataclysm;

import net.minecraft.world.entity.LivingEntity;

import java.util.function.Predicate;

/**
 * 由外部模组（Modular Golems）注入的实体状态判定，避免 mob_weapon_api 反向依赖它。
 */
public class WeaponStates {

	private static Predicate<LivingEntity> ignisBlue = e -> false;

	public static void setIgnisBlue(Predicate<LivingEntity> func) {
		ignisBlue = func;
	}

	public static boolean isIgnisBlue(LivingEntity e) {
		return ignisBlue.test(e);
	}

}
