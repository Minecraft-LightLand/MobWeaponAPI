package dev.xkmc.mob_weapon_api.util;

import dev.xkmc.mob_weapon_api.api.projectile.UseTimeAnimation;
import dev.xkmc.mob_weapon_api.registry.UseTimeAnimationRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * {@code UseTime} / {@code PrevUseTime} 驱动动画的通用推进器。
 * <p>
 * 这类物品原本靠原版 {@code Item#inventoryTick} 的<b>客户端</b>分支推进进度，但
 * 非玩家的 {@code LivingEntity}（没有 inventory）根本收不到 {@code inventoryTick}，
 * 傀儡/女仆之类的实体上动画永远卡住；即使有人 tick 它，{@code UseTime} 的写入也会被每 tick 的
 * 装备同步（{@code detectEquipmentUpdates}）覆盖回服务端旧值。
 * <p>
 * 这里对任意 {@code LivingEntity} 统一接管（{@link UseTimeAnimationRegistry} 里登记过的物品）：
 * <ul>
 *   <li>服务端：每 tick 推进 {@code UseTime}（使用中 +step 到 max，松手 −decay），经装备同步发给客户端；</li>
 *   <li>客户端：每 tick 按「起手 tick 基准」重写 {@code Prev/Use}（不读可能残留上一发值的
 *       {@code getClientUseTick()}）；</li>
 *   <li>客户端渲染帧：{@code RenderLivingEvent.Pre} 里再写一次——服务端同步包是<b>在帧间</b>到达的，
 *       只在 tick 末尾对齐会被它盖回去，插值 {@code prev + pt * (cur - prev)} 于是每帧回摆
 *       （表现为弓身/弓弦、枪身连着胳膊高频抖动）。</li>
 * </ul>
 * 玩家不在此列（原版自己就会 tick）。
 */
public class UseTimeAnimationHandler {

	public static final String USE_TIME = "UseTime";
	public static final String PREV_USE_TIME = "PrevUseTime";

	private static final Map<LivingEntity, ClientState> CLIENT_STATE = new WeakHashMap<>();

	/** 单只手的客户端状态。 */
	private static final class HandState {
		Item item;
		int useStart = -1;
		int last;
		int decayStart = -1;
		int decayFrom;
		boolean wasUsing;
	}

	private static final class ClientState {
		final HandState[] hands = {new HandState(), new HandState()};
	}

	public static void onLivingTick(LivingEvent.LivingTickEvent event) {
		LivingEntity living = event.getEntity();
		if (living instanceof Player) return;
		if (living.level().isClientSide) clientTick(living);
		else serverTick(living);
	}

	/**
	 * 通用 inventoryTick 派发方（某个 mod 自己的装备槽 tick）是否应跳过这件物品。
	 * <p>
	 * 由本系统接管的物品一律跳过——否则就是第二个写入者；唯一例外是
	 * {@link UseTimeAnimation#tickInventoryOnServer} 为 true 且当前是服务端
	 * （那类物品在服务端还有与动画无关的被动逻辑）。
	 */
	public static boolean skipInventoryTick(ItemStack stack, boolean clientSide) {
		UseTimeAnimation anim = UseTimeAnimationRegistry.get(stack);
		return anim != null && (clientSide || !anim.tickInventoryOnServer(stack));
	}

	/** 服务端：使用中 +step 到 max，松手 −decay；到 0 后把 PrevUseTime 也归零（否则空闲时插值每帧回荡）。 */
	private static void serverTick(LivingEntity living) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = living.getItemInHand(hand);
			UseTimeAnimation anim = UseTimeAnimationRegistry.get(stack);
			if (anim == null || !anim.advanceOnServer(stack)) continue;
			boolean using = living.isUsingItem() && living.getUsedItemHand() == hand;
			int useTime = anim.getUseTime(stack);
			int max = anim.getMaxLoadTime(stack);
			if (using) {
				// 满蓄后也必须每 tick 写一次：setUseTime 会把 PrevUseTime 对齐成上一值，
				// 到端点后两值相等插值才恒等；否则 Prev 永远停在 max−1，每帧摆一次（模型抖）。
				anim.setUseTime(stack, Math.min(max, useTime + anim.getUseStep(stack)));
			} else if (useTime > 0) {
				int next = Math.max(0, useTime - anim.getDecayStep(stack));
				if (next <= 0) {
					// 回退到 0 时两个字段一起归零：否则 Prev=旧值 / Use=0 悬着，空闲时每帧回荡。
					CompoundTag tag = rawTag(stack);
					tag.putInt(PREV_USE_TIME, 0);
					tag.putInt(USE_TIME, 0);
				} else {
					anim.setUseTime(stack, next);
				}
			} else if (rawTag(stack).getInt(PREV_USE_TIME) != 0) {
				rawTag(stack).putInt(PREV_USE_TIME, 0);
			}
		}
	}

	/** 客户端 tick：以「起手 tick」为基准写连续值，并维护起手/回退的状态机。 */
	private static void clientTick(LivingEntity living) {
		ClientState cs = CLIENT_STATE.computeIfAbsent(living, k -> new ClientState());
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = living.getItemInHand(hand);
			UseTimeAnimation anim = UseTimeAnimationRegistry.get(stack);
			if (anim == null || !anim.writeOnClient(stack)) continue;
			HandState st = cs.hands[hand.ordinal()];
			if (st.item != stack.getItem()) {
				// 换了一把（甚至换了一类）武器：进度不该继承
				st.item = stack.getItem();
				st.useStart = -1;
				st.last = 0;
				st.decayStart = -1;
				st.wasUsing = false;
			}
			boolean using = living.isUsingItem() && living.getUsedItemHand() == hand;
			// 上一 tick 的进度：afterClientUseTick 用它判断「这一 tick 是否刚好蓄满」。
			int prevUse = st.last;
			if (using) {
				if (st.useStart < 0) st.useStart = living.tickCount;
				int max = anim.getMaxLoadTime(stack);
				int c = Math.min(living.tickCount - st.useStart + 1, max);
				writeUsing(c, max, stack);
				st.last = c;
				st.decayStart = -1;
			} else if (st.wasUsing) {
				st.useStart = -1;
				st.decayFrom = st.last;
				st.decayStart = living.tickCount;
			} else if (st.decayStart < 0 && anim.getUseTime(stack) > 0) {
				// 空闲时被服务端那份旧 tag（advanceOnServer=false，服务端不会自己衰减）弹回来：
				// 直接清 0，不再走一遍衰减，否则每 4~5 tick 就重放一次 3→2→1→0。
				zeroIdle(stack);
			}
			if (!using) writeDecay(anim, stack, st, living.tickCount);
			anim.afterClientUseTick(living, stack, anim.getUseTime(stack), prevUse, using);
			st.wasUsing = using;
		}
	}

	/**
	 * 渲染帧对齐（{@code RenderLivingEvent.Pre}）：服务端同步包在帧间到达会把 tick 末尾写好的值
	 * 盖回略滞后的旧值 → 插值回摆。这里每帧按同一公式再写一遍，保证这一帧读到的是连续值。
	 */
	public static void rewriteForRender(LivingEntity living) {
		if (living instanceof Player) return;
		ClientState cs = CLIENT_STATE.get(living);
		if (cs == null) return;
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = living.getItemInHand(hand);
			UseTimeAnimation anim = UseTimeAnimationRegistry.get(stack);
			if (anim == null || !anim.writeOnClient(stack)) continue;
			HandState st = cs.hands[hand.ordinal()];
			if (st.item != stack.getItem()) continue;
			boolean using = living.isUsingItem() && living.getUsedItemHand() == hand;
			if (using) {
				if (st.useStart < 0) continue;
				int max = anim.getMaxLoadTime(stack);
				writeUsing(Math.min(living.tickCount - st.useStart + 1, max), max, stack);
			} else {
				writeDecay(anim, stack, st, living.tickCount);
				// 同步包是在帧间到达的：客户端 tick 没来得及清的话，渲染前再清一次。
				// 但 st.wasUsing 说明「松手」这一刻刚在帧间发生、clientTick 还没来得及处理
				// （下一 tick 会走 wasUsing → 衰减）—— 这时不能 zeroIdle：否则先闪一帧 Use=0（完全释放）
				// 再开始 40→35→… 的回退动画。
				if (!st.wasUsing && st.decayStart < 0 && anim.getUseTime(stack) > 0) zeroIdle(stack);
			}
		}
	}

	/** 使用中的进度：c>=max 时饱和成 max/max（插值恒 1），否则 c−1/c。 */
	private static void writeUsing(int c, int max, ItemStack stack) {
		CompoundTag tag = rawTag(stack);
		if (c >= max) {
			tag.putInt(PREV_USE_TIME, max);
			tag.putInt(USE_TIME, max);
		} else {
			tag.putInt(PREV_USE_TIME, Math.max(0, c - 1));
			tag.putInt(USE_TIME, c);
		}
	}

	/** 松手回退：从结束时的真实进度（而不是写死满值）每 tick −step，退到 0 后对齐两个字段。 */
	private static void writeDecay(UseTimeAnimation anim, ItemStack stack, HandState st, int tickCount) {
		if (st.decayStart < 0) return;
		int step = anim.getDecayStep(stack);
		int dt = tickCount - st.decayStart;
		int prev = Math.max(0, st.decayFrom - step * dt);
		int cur = Math.max(0, st.decayFrom - step * (dt + 1));
		CompoundTag tag = rawTag(stack);
		if (cur <= 0) {
			// 退到底必须把 PrevUseTime 也归零：只写 use=0 而 prev 留 1 的话，
			// getLerpedUseTime 每帧在 1 和 0 之间来回插值 → 空闲时手臂一直抖。
			tag.putInt(PREV_USE_TIME, 0);
			tag.putInt(USE_TIME, 0);
			st.decayStart = -1;
			return;
		}
		tag.putInt(PREV_USE_TIME, prev);
		tag.putInt(USE_TIME, cur);
	}

	private static void zeroIdle(ItemStack stack) {
		CompoundTag tag = rawTag(stack);
		tag.putInt(PREV_USE_TIME, 0);
		tag.putInt(USE_TIME, 0);
	}

	private static CompoundTag rawTag(ItemStack stack) {
		return stack.getOrCreateTag();
	}

}
