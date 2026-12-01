package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IInfiniteHoldBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** 守卫者护手：持续把周围生物拉向自己；拉到近战距离后由 melee 接手。 */
public class GuardHoldBehavior implements IInfiniteHoldBehavior {

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return 11;
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		return 1;
	}

	@Override
	public void tickUsing(ProjectileWeaponUser user, ItemStack stack, int time) {
		// 玩家侧 onUseTick 是<b>每 tick</b>拉一次（0.1 格速度），每 4 tick 拉一次几乎看不出位移。
		MWCataProxy.guardPull(user.user());
	}


	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}

	/** 远距牵引、贴身改由近战出手。 */
	@Override
	public boolean preferMeleeWhenClose() {
		return true;
	}
}
