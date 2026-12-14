package dev.xkmc.mob_weapon_api.api.goals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

public interface IMeleeGoal {

	default Goal asGoal() {
		return (Goal) this;
	}

	boolean canReachTarget(LivingEntity target);

	int getMeleeInterval();

	/**
	 * 近战目标是否正被某个<b>离地类技能</b>（大跳 / 冲锋 / 后撤）占用。
	 * <p>
	 * 这类技能进行中时近战 goal 持有 MOVE+LOOK，远程 / hold goal <b>绝不能抢占</b>，
	 * 否则落地结算跑不到（表现为「落地呆一下再突然结算」「只放远程不放跳斩」）。
	 * <p>
	 * 注意它<b>不等于</b> {@code !mob.onGround()}：被击飞、从方块边缘走空、游泳、自由落体
	 * 这些「真滞空」并不持有技能锁，此时武器应当照常可用。默认 false。
	 */
	default boolean isBusy() {
		return false;
	}

}
