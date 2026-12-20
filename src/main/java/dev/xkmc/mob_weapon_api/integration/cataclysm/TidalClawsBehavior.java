package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IInstantWeaponBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 潮汐利爪：灾变玩家侧是「左键甩触手把目标拽过来」。
 * 傀儡侧用 INSTANT/OFFENSIVE：瞬发拽人，够得着时也能直接近战。
 */
public class TidalClawsBehavior implements IInstantWeaponBehavior {

	@Override
	public double range(ProjectileWeaponUser user, ItemStack stack) {
		return 16;
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target) {
		int cd = MWCataProxy.tidalTendon(user.user(), target);
		setCD(user.user(), stack, cd);
		return cd;
	}

}
