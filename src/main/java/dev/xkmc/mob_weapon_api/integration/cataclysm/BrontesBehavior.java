package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.example.behavior.ThrowableBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class BrontesBehavior extends ThrowableBehavior {

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return 20;
	}

	@Override
	public float getSpeed(ItemStack stack, Projectile proj) {
		return 2.5f;
	}

	@Override
	public float getGravity(ItemStack stack, Projectile proj) {
		return 0.1f;
	}

	@Override
	protected @Nullable Projectile getProjectile(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		return MWCataProxy.brontes(user.user(), stack, target);
	}


	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		int ret = super.trigger(user, stack, target, time);
		setCD(user.user(), stack, ret);
		return ret;
	}

	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
