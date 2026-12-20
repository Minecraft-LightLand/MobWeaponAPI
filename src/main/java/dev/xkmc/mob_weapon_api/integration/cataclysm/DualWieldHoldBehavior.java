package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IHoldWeaponBehavior;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 需要「副手持同一件武器」才能蓄力释放的 HOLD 行为（灾变歼灭战锤 / 献祭者：玩家侧 {@code use} 就是检查另一只手是否同一物品）。
 * 单持时不进入蓄力，傀儡回落到纯近战。
 */
public abstract class DualWieldHoldBehavior implements IHoldWeaponBehavior {

	protected static boolean dualWield(LivingEntity user, ItemStack stack) {
		return user.getOffhandItem().is(stack.getItem());
	}

	@Override
	public boolean isValid(ProjectileWeaponUser user, ItemStack stack) {
		return dualWield(user.user(), stack) && IHoldWeaponBehavior.super.isValid(user, stack);
	}

	@Override
	public void startHolding(LivingEntity user, ItemStack stack, InteractionHand hand) {
		if (!dualWield(user, stack)) {
			user.stopUsingItem();
			return;
		}
		IHoldWeaponBehavior.super.startHolding(user, stack, hand);
	}

}
