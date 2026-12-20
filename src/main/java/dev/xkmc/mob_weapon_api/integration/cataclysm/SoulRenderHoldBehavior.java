package dev.xkmc.mob_weapon_api.integration.cataclysm;

import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.mob_weapon_api.api.projectile.ProjectileWeaponUser;
import dev.xkmc.mob_weapon_api.api.simple.IHoldWeaponBehavior;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * 断魂战戟：灾变玩家侧「普通长按右击 = 突进，潜行长按右击 = 环身幻影戟」。
 * <p>
 * 傀儡按距离二选一：远（>{@link #NEAR} 格）突进，近则环身幻影戟。
 * 蓄力时长也随距离增长——玩家侧冲量是 {@code 0.1 × clamp(已蓄力, 0, 60)}，
 * 固定时长要么近处磨蹭、要么远处冲不到目标。
 */
public class SoulRenderHoldBehavior implements IHoldWeaponBehavior {

	/** 低于此距离走潜行形态（环身幻影戟）。 */
	private static final double NEAR = 6;
	/** 突进形态的最大射程。 */
	private static final double MAX_RANGE = 24;
	/** 最近距离时的蓄力（幻影戟形态）。 */
	private static final int MIN_HOLD = 20;
	/** 最远距离时的蓄力，与玩家侧冲量 clamp 上限 60 对齐。 */
	private static final int MAX_HOLD = 60;

	@Override
	public double range(LivingEntity user, ItemStack stack) {
		return MAX_RANGE;
	}

	/**
	 * 蓄力时长按距离给：近处（{@link #NEAR} 格内，走幻影戟形态）只需 {@link #MIN_HOLD}；
	 * 越远蓄得越久，最远 {@link #MAX_RANGE} 格蓄满 {@link #MAX_HOLD}。
	 * <p>
	 * 玩家侧突进冲量是 {@code 0.1 × clamp(已蓄力, 0, 60)}，蓄不够就冲不到目标身上。
	 * 固定一个时长没法同时兼顾「近处别磨蹭」和「远处要冲得到」。
	 */
	@Override
	public int holdTime(LivingEntity user, ItemStack stack) {
		LivingEntity target = user instanceof Mob m ? m.getTarget() : null;
		if (target == null) return MIN_HOLD;
		double dist = user.distanceTo(target);
		if (dist <= NEAR) return MIN_HOLD;
		double pct = Math.min(1, (dist - NEAR) / (MAX_RANGE - NEAR));
		return (int) Math.round(MIN_HOLD + pct * (MAX_HOLD - MIN_HOLD));
	}

	@Override
	public int trigger(ProjectileWeaponUser user, ItemStack stack, LivingEntity target, int time) {
		LivingEntity e = user.user();
		double dist = e.distanceTo(target);
		int cd;
		if (dist > NEAR) {
			// 远：普通形态（突进）
			MWCataProxy.soulRenderRush(e, time);
			cd = 20;
		} else {
			// 近：潜行形态（环身幻影戟）
			cd = MWCataProxy.spawnHalberd(e);
		}
		setCD(e, stack, cd);
		return cd;
	}


	/** 近战型 HOLD：只用「蓄力/持续使用」出招，不挥砍。挥砍会把 meleeTime 拉满，hold 分支永远进不去。 */
	@Override
	public boolean canMelee() {
		return false;
	}
}
