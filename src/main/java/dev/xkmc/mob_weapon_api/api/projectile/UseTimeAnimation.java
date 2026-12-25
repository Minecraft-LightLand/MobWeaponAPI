package dev.xkmc.mob_weapon_api.api.projectile;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 由两个 NBT 整数字段 {@code UseTime} / {@code PrevUseTime} 驱动的蓄力动画
 * （原版及大部分模组的弓、枪都以 {@code getLerpedUseTime = prev + partialTicks * (cur - prev)} 插值）。
 * <p>
 * 这类物品的 {@code UseTime} 由 {@link dev.xkmc.mob_weapon_api.util.UseTimeAnimationHandler}
 * 统一推进并对齐（客户端每 tick 一次 + 渲染帧再一次），
 * 这样任何使用该武器的生物（不只某个 mod 的实体）都能得到正确的拉弓/蓄力动画。
 * <p>
 * 其他会 tick 物品的代码（例如某个 mod 自己的通用 inventoryTick 派发）应先查
 * {@code UseTimeAnimationRegistry.isManaged(stack)}，命中的物品不要再 tick，
 * 否则多个写入者会把 {@code PrevUseTime} 与 {@code UseTime} 反复拉开 → 模型高频抖动。
 */
public interface UseTimeAnimation {

	/** 当前蓄力进度（读 {@code UseTime}）。 */
	int getUseTime(ItemStack stack);

	/** 写蓄力进度，并把 {@code PrevUseTime} 写成调用前的 {@code UseTime}（{@code setUseTime} 语义）。 */
	void setUseTime(ItemStack stack, int value);

	/** 满蓄所需的 UseTime；到达后不再推进（插值保持 1.0）。 */
	int getMaxLoadTime(ItemStack stack);

	/** 使用中每 tick 的增量。默认 1。 */
	default int getUseStep(ItemStack stack) {
		return 1;
	}

	/** 松手（未使用）时每 tick 的减量。默认 5。 */
	default int getDecayStep(ItemStack stack) {
		return 5;
	}

	/**
	 * 服务端是否也推进 {@code UseTime}。
	 * <p>
	 * 默认 true（弓、护手这类「服务端是唯一真值」的物品）。
	 * 少数物品的进度由<b>客户端</b>持有、再通过自己的网络包推回服务端
	 * （AC 射线枪的 {@code ChargeUsed} / {@code RayX/Y/Z} 就是这样），
	 * 那种物品必须返回 false：服务端再推进一次就会与客户端推上来的 tag 不一致，
	 * 每 tick 被装备同步包盖回去 → 客户端进度滞后、来回跳。
	 */
	default boolean advanceOnServer(ItemStack stack) {
		return true;
	}

	/**
	 * 客户端是否由本系统推进/对齐 {@code UseTime}。
	 * <p>
	 * 默认 true（客户端按「起手 tick 基准」写连续值）。
	 * 「服务端独占推进、客户端只读同步值」的物品必须返回 false —— 否则客户端本地推进
	 * 与服务端同步值打架，{@code UseTime} 会在两个值之间逐帧翻转。
	 */
	default boolean writeOnClient(ItemStack stack) {
		return true;
	}

	/**
	 * 服务端是否仍要照常跑一次 {@code Item#inventoryTick}。
	 * <p>
	 * 默认 false：{@code UseTime} 已由本系统在服务端推进，再让原版 inventoryTick 跑一遍
	 * 就是第二个写入者。只有「服务端 inventoryTick 里还有与动画无关的被动逻辑」的物品才该返回 true
	 * （例：射线枪的日光附魔会在白天慢慢掉充能）。
	 */
	default boolean tickInventoryOnServer(ItemStack stack) {
		return false;
	}

	/**
	 * 客户端每 tick、{@code UseTime} 写完之后调用（{@code useTime} 为刚写的值，{@code prevUseTime} 为上一 tick 的值）。
	 * 给「除了 UseTime 之外还有别的客户端状态要跟着推进」的物品用（如恐惧之弓的 PerfectShotTicks）。
	 */
	default void afterClientUseTick(LivingEntity user, ItemStack stack, int useTime, int prevUseTime, boolean using) {
	}

}
