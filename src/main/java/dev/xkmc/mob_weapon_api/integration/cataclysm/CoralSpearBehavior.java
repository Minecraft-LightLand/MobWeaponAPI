package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.example.behavior.ThrowableBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class CoralSpearBehavior extends ThrowableBehavior {

	@Override
	protected @Nullable Projectile getProjectile(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		return MWCataProxy.coralSpear(user.user(), user.user().level(), stack);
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
