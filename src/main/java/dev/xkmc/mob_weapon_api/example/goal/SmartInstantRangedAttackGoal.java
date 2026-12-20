package dev.xkmc.mob_weapon_api.example.goal;

import dev.xkmc.mob_weapon_api.api.ai.IWeaponHolder;
import dev.xkmc.mob_weapon_api.api.goals.IMeleeGoal;
import dev.xkmc.mob_weapon_api.api.simple.IInstantWeaponBehavior;
import dev.xkmc.mob_weapon_api.registry.WeaponRegistry;
import dev.xkmc.mob_weapon_api.registry.WeaponStatus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public class SmartInstantRangedAttackGoal<E extends Mob> extends SmartRangedAttackGoal<E> {

	private int attackTime = -1;

	public SmartInstantRangedAttackGoal(E mob, IMeleeGoal melee, double speed) {
		super(mob, mob instanceof IWeaponHolder h ? h : IWeaponHolder.simple(mob), melee, speed, 0);
	}

	public SmartInstantRangedAttackGoal(E mob, IWeaponHolder holder, IMeleeGoal melee, double speed, double radius) {
		super(mob, holder, melee, speed, radius);
	}

	@Override
	public boolean mayActivate(ItemStack stack) {
		var weapon = WeaponRegistry.INSTANT.get(mob, stack);
		return weapon.isPresent() && weapon.get().isValid(holder.toUser(), stack);
	}

	@Override
	public Optional<WeaponStatus> getWeaponStatus(ItemStack stack) {
		return WeaponRegistry.INSTANT.getProperties(stack);
	}

	/**
	 * 只判断"还有没有弹药"，不看冷却。
	 * {@code mayActivate} 含 {@code isValid()}（读 NBT 冷却），冷却期间 {@code checkSwitch} 会误判成
	 * "打不出去"而把武器换到副手；换手后新主手仍在冷却，下一轮又被换回来，形成主副手来回切换的死循环。
	 * 但"弹药耗尽要切近战"必须能识别，所以这里用 {@code hasAmmo}（不含冷却）。
	 */
	@Override
	public boolean isAvailable(ItemStack stack) {
		var weapon = WeaponRegistry.INSTANT.get(mob, stack);
		return weapon.isPresent() && weapon.get().hasAmmo(holder.toUser(), stack);
	}

	@Override
	public void stop() {
		attackTime = -1;
		// 必须回调父类：它会 setAggressive(false) / setInRangeAttack(false) / 重置 seeTime 与 meleeTime /
		// stopUsingItem。漏掉的话，傀儡用完一次 INSTANT 远程武器后 isAggressive() 与 IS_IN_RANGE_ATTACK
		// 会一直残留 true —— 表现为模型保持攻击预备姿势、阻尼盾极化一直停在「远程吸引」模式。
		super.stop();
	}

	/**
	 * 与 {@code SmartHoldRangedAttackGoal} 同一处理：注册表允许「近战型」武器登记在 INSTANT 里
	 * （{@code WeaponStatus.MELEE}，例如灾变虚空锻锤 / 炼狱锻锤 / 远古之矛）。
	 * 父类 {@code canUse()} 硬要求 {@code isRanged}，会把这类武器永久挡掉 → 只剩近战挥砍。
	 */
	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || !target.isAlive()) return false;
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		Optional<WeaponStatus> status = getWeaponStatus(stack);
		if (status.isEmpty()) return false;
		if (status.get().isMelee()) {
			// 大跳 / 冲锋 / 后撤进行中绝不抢占：这些离地技能占用 MOVE+LOOK，
			// 被 INSTANT goal 抢走就永远跑不到落地结算（表现为「落地呆一秒再突然结算」）。
			// <p>
			// 用 {@code melee.isBusy()}（技能占用锁）而不是 {@code !mob.onGround()}：后者是错误代理，
			// 它会连「被击飞 / 走空 / 游泳 / 骑乘」这类真滞空也挡掉 —— 骑乘时乘客由 {@code positionRider}
			// 摆放、自己不做碰撞，{@code onGround()} 恒为 false，于是骑上去就永久哑火。
			// 真滞空（非技能占用）时武器应当照常可用。
			if (melee.isBusy()) return false;
			// 目标已进入近战射程：把出手权交回近战 goal。
			// 近战 goal 负责贴身拉扯、挥击，并且是<b>大跳与冲锋的唯一入口</b>
			// （大跳在 GolemMeleeGoal.doRealAttack 里、冲锋 Goal 也需要近战 goal 存活）。
			// 不这么做的话，INSTANT 武器只要冷却好了就常驻 META 占住 MOVE+LOOK，
			// 表现为「一直贴着目标放技能、不会拉扯、也永远不放跳斩/冲锋」。
			// <p>
			// 前提同样是近战真能接手：炼狱锻锤 / 虚空锻锤这类武器 {@code canMelee()=false}，
			// 近战 goal 拿着它们并不出招；无条件让位会让它们「一旦接敌就再也不放技能」，
			// 只有目标走远到近战距离外才恢复。
			var weapon = WeaponRegistry.INSTANT.get(mob, stack);
			if (melee.canReachTarget(target) && weapon.isPresent() && weapon.get().canMelee()) return false;
			return mayActivate(stack) || isAvailable(stack);
		}
		return super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || !target.isAlive()) return false;
		return canUse();
	}

	/** 近战型 INSTANT 武器不保持距离，否则会在射程边缘来回后退。 */
	@Override
	protected boolean keepDistance(ItemStack stack) {
		// 只有「纯近战型」（MELEE 且非 RANGED，如炼狱锻锤 / 虚空锻锤）才不保持距离；
		// OFFENSIVE（潮汐利爪等）带远程形态，要像远程武器一样保持距离。
		if (getWeaponStatus(stack).map(s -> s.isMelee() && !s.isRanged()).orElse(false)) return false;
		var weapon = WeaponRegistry.INSTANT.get(mob, stack);
		return weapon.map(IInstantWeaponBehavior::keepDistance).orElse(true);
	}
	@Override
	public double range(ItemStack stack) {
		var weapon = WeaponRegistry.INSTANT.get(mob, stack);
		return weapon.map(b -> b.range(holder.toUser(), stack)).orElse(0.0);
	}


	public void tick() {
		doMelee();
		strafing();
		if (attackTime > 0) {
			attackTime--;
			return;
		}
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		var weapon = WeaponRegistry.INSTANT.get(mob, stack);
		if (weapon.isEmpty()) return;
		LivingEntity target = mob.getTarget();
		var user = holder.toUser();
		// 必须检查冷却：以前只判距离，冷却中的武器每 tick 都会再触发一次，
		// 表现为炼狱锻锤 / 虚空锻锤这类 INSTANT 武器「没有冷却、一直放技能」。
		if (seeTime > 0 && target != null && weapon.get().isValid(user, stack) &&
				mob.distanceTo(target) < weapon.get().range(user, stack)) {
			attackTime = weapon.get().trigger(user, stack, target);
		}
	}


	@Override
	public void performRangedAttack(LivingEntity target, float power, ItemStack stack, InteractionHand hand) {
	}

}
