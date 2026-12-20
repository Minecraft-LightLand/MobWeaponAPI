package dev.xkmc.mob_weapon_api.example.goal;

import dev.xkmc.mob_weapon_api.api.ai.IWeaponHolder;
import dev.xkmc.mob_weapon_api.api.goals.IMeleeGoal;
import dev.xkmc.mob_weapon_api.api.simple.IHoldWeaponBehavior;
import dev.xkmc.mob_weapon_api.registry.WeaponRegistry;
import dev.xkmc.mob_weapon_api.registry.WeaponStatus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public class SmartHoldRangedAttackGoal<E extends Mob> extends SmartRangedAttackGoal<E> {

	private int attackTime = -1;

	public SmartHoldRangedAttackGoal(E mob, IMeleeGoal melee, double speed) {
		super(mob, mob instanceof IWeaponHolder h ? h : IWeaponHolder.simple(mob), melee, speed, 0);
	}

	public SmartHoldRangedAttackGoal(E mob, IWeaponHolder holder, IMeleeGoal melee, double speed, double radius) {
		super(mob, holder, melee, speed, radius);
	}

	public Optional<IHoldWeaponBehavior> get(ItemStack stack) {
		return WeaponRegistry.HOLD.get(mob, stack);
	}

	@Override
	public Optional<WeaponStatus> getWeaponStatus(ItemStack stack) {
		return WeaponRegistry.HOLD.getProperties(stack);
	}

	@Override
	public boolean mayActivate(ItemStack stack) {
		var weapon = get(stack);
		return weapon.isPresent() && weapon.get().isValid(holder.toUser(), stack);
	}

	/**
	 * 放宽父类限制：{@code WeaponRegistry.HOLD} 允许登记「近战型」武器（{@code WeaponStatus.MELEE}，
	 * 例如灾变绞肉锯）。父类 {@link SmartRangedAttackGoal#canUse()} 硬要求 {@code isRanged}，
	 * 会把这类武器的 hold goal 永久挡掉 → 只剩近战 goal 挥砍。这里对近战型 HOLD 武器放行。
	 */
	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || !target.isAlive()) return false;
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		Optional<WeaponStatus> status = getWeaponStatus(stack);
		if (status.isEmpty()) return false;
		// 大跳 / 冲锋 / 后撤进行中绝不抢占：这些离地技能占用 MOVE+LOOK，
		// 被 hold goal 抢走就永远跑不到落地结算（表现为「落地呆一下再突然结算」）。
		// <p>
		// 用 {@code melee.isBusy()}（技能占用锁）而不是 {@code !mob.onGround()}：后者是错误代理，
		// 会连「被击飞 / 走空 / 游泳 / 骑乘」这类真滞空也挡掉 —— 骑乘时乘客由 {@code positionRider}
		// 摆放、自己不做碰撞，{@code onGround()} 恒为 false，于是骑上去就永久哑火。
		// 真滞空（非技能占用）时武器应当照常可用。
		if (melee.isBusy()) return false;
		// 贴身就该出手的武器（守卫者护手）：进了近战射程就不启动，交给近战 goal。
		// 只在 canContinueToUse 里拦会变成「启动→立刻停→再启动」的高频抖动。
		var weapon = get(stack);
		if (weapon.isPresent() && weapon.get().preferMeleeWhenClose() && melee.canReachTarget(target)) return false;
		// OFFENSIVE（神怒长槊 / 擎雷巨锤 / 漩涡护手…）进入近战射程后交给近战 goal：
		// 只有近战 goal 活着才会拉扯、才会放跳斩与冲锋。纯 MELEE（绞肉锯）必须常驻，不能这样让位。
		// <p>
		// 但「让位」的前提是近战真的能接手。壁垒护手 / 断魂战戟这类武器 {@code canMelee()=false}，
		// 近战 goal 拿着它们只会挥空、并不出招；若无条件让位，它们一进近战距离就永久哑火
		// （壁垒护手表现为原地抽搐，断魂战戟表现为只放远程突进、不放近身幻影戟）。
		// 所以这里加一条：近战出不了招就不让位。
		if (status.get().isMelee() && status.get().isRanged() && weapon.isPresent()
				&& weapon.get().canMelee() && melee.canReachTarget(target)) return false;
		if (status.get().isMelee())
			// 近战型 HOLD 也要走「可用性」判定（冷却 / 双持等），否则像歼灭战锤这种需要副手同物品的武器，
			// 单持时 hold goal 仍会激活，傀儡会一直保持距离却永远蓄不出招（表现为无限后退）。
			return mayActivate(stack);
		return super.canUse();
	}

	/**
	 * HOLD 类武器必须<b>有目标</b>才继续跑。
	 * <p>
	 * 父类是 {@code canUse() || !mob.getNavigation().isDone()}：目标消失后导航往往还没走完，
	 * goal 会继续存活，{@code start()} 设下的 {@code setAggressive(true)} 就一直不复位，
	 * 模型的 {@code ArmPose.ITEM} 让傀儡一直抬着手——看起来像"脱战了还举着武器不放"。
	 * 弓没这个问题是因为它的 goal 由 target 驱动、目标没了立刻停。
	 */
	@Override
	public boolean canContinueToUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || !target.isAlive()) return false;
		// 不能直接委托父类：父类是 {@code canUse() || !navigation.isDone()}，
		// 目标刚消失时导航往往还没走完，goal 会继续存活，{@code start()} 里的
		// {@code setAggressive(true)} 一直不复位 → 模型保持 ArmPose.ITEM（抬着手）。
		// 这跟具体是哪把武器无关，所有 HOLD 类武器共用这条路径。
		if (!canUse()) return false;
		return true;
	}

	@Override
	public void stop() {
		attackTime = -1;
		super.stop();
	}

	/** 同 {@code SmartInstantRangedAttackGoal#isAvailable}：只判断弹药，不看冷却。 */
	@Override
	public boolean isAvailable(ItemStack stack) {
		var w = get(stack);
		return w.isPresent() && w.get().hasAmmo(holder.toUser(), stack);
	}

	@Override
	public double range(ItemStack stack) {
		var weapon = get(stack);
		return weapon.map(b -> b.range(mob, stack)).orElse(0.0);
	}

	@Override
	protected boolean keepDistance(ItemStack stack) {
		// 近战型 HOLD 武器（WeaponStatus.MELEE，如灾变绞肉锯）不保持距离，否则进不了近战射程、
		// 永远满足不了 withInRange → 不进入"使用中"→ onUseTick 持续伤害失效。
		// 只有「纯近战型」（MELEE 且非 RANGED，如绞肉锯）才不保持距离；
		// OFFENSIVE（神怒长槊 / 漩涡护手 / 断魂战戟等）带远程形态，必须像远程武器一样保持距离，
		// 否则会一路贴脸，且与 melee goal 的 hasRangeAttack 后退逻辑叠加成「反复拉扯」。
		if (getWeaponStatus(stack).map(s -> s.isMelee() && !s.isRanged()).orElse(false)) return false;
		var weapon = get(stack);
		return weapon.map(IHoldWeaponBehavior::keepDistance).orElse(true);
	}

	@Override
	protected void onMelee() {
		if (mob.isUsingItem()) {
			mob.stopUsingItem();
		}
		super.onMelee();
	}

	public void tick() {
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		var weapon = get(stack);
		if (weapon.isEmpty()) return;
		if (weapon.get().canMelee()) doMelee();
		strafing();
		LivingEntity target = mob.getTarget();
		boolean invalidTarget = target == null || !target.isAlive();
		boolean withInRange = !invalidTarget && mob.distanceTo(target) < weapon.get().range(mob, stack);
		var user = holder.toUser();
		boolean preferMelee = weapon.get().preferMeleeWhenClose() && !invalidTarget && melee.canReachTarget(target);
		if (mob.isUsingItem()) {
			boolean infiniteUse = weapon.get().infiniteUse(mob, stack);
			if (preferMelee) {
				// 贴身了：交回近战 goal（守卫者护手这类「先拉扯、贴身再揍」的武器）
				mob.stopUsingItem();
			} else if (seeTime < -60 || infiniteUse && !withInRange) {
				mob.stopUsingItem();
			} else if (seeTime > 0 && !invalidTarget) {
				int i = mob.getTicksUsingItem();
				if (!infiniteUse && i >= weapon.get().holdTime(mob, stack)) {
					attackTime = weapon.get().trigger(user, stack, target, i);
					mob.stopUsingItem();
				} else {
					weapon.get().tickUsing(user, stack, i);
				}
			}
		} else if (!preferMelee && meleeFinished() && --attackTime <= 0 && seeTime >= -60 && withInRange) {
			mob.startUsingItem(holder.getWeaponHand());
            weapon.get().startHolding(user.user(), stack, holder.getWeaponHand());
		}
	}

	@Override
	public void performRangedAttack(LivingEntity target, float power, ItemStack stack, InteractionHand hand) {
	}

}
