package dev.xkmc.mob_weapon_api.integration.alexscaves;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.enchantment.ACEnchantmentRegistry;
import com.github.alexmodguy.alexscaves.server.item.DreadbowItem;
import com.github.alexmodguy.alexscaves.server.item.GalenaGauntletItem;
import com.github.alexmodguy.alexscaves.server.item.RaygunItem;
import com.github.alexmodguy.alexscaves.server.message.UpdateItemTagMessage;
import dev.xkmc.mob_weapon_api.api.projectile.UseTimeAnimation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 亚历克斯洞穴里靠 {@code UseTime} / {@code PrevUseTime} 驱动动画的武器。
 * <ul>
 *   <li>恐惧之弓（Dreadbow）：拉弓进度，{@code getPullingAmount = getLerpedUseTime / getMaxLoadTime}；
 *       maxLoad 吃 {@code DARK_NOCK} 附魔（40 − 8×等级），{@code RELENTLESS_DARKNESS} 时满蓄 5 且每 tick +3。</li>
 *   <li>射线枪（Raygun）、方铅护手（GalenaGauntlet）：蓄力/展开进度满值 5、使用中 +1、松手每 tick −1。</li>
 * </ul>
 * 这三把的物品模型（射线枪连手臂、护手连手指）都按 {@code getLerpedUseTime} 摆位，
 * 所以 {@code PrevUseTime} 与 {@code UseTime} 一旦被拉开，就会整条手臂/整只护手高频抖动
 * —— 必须只有一个写入者，并在渲染帧再对齐一次（由本系统统一负责）。
 */
public class ACUseTimeAnimation {

	public static final UseTimeAnimation DREADBOW = new UseTimeAnimation() {
		@Override
		public int getUseTime(ItemStack stack) {
			return DreadbowItem.getUseTime(stack);
		}

		@Override
		public void setUseTime(ItemStack stack, int value) {
			DreadbowItem.setUseTime(stack, value);
		}

		@Override
		public int getMaxLoadTime(ItemStack stack) {
			if (stack.getEnchantmentLevel(ACEnchantmentRegistry.RELENTLESS_DARKNESS.get()) > 0) return 5;
			return 40 - 8 * stack.getEnchantmentLevel(ACEnchantmentRegistry.DARK_NOCK.get());
		}

		@Override
		public int getUseStep(ItemStack stack) {
			return stack.getEnchantmentLevel(ACEnchantmentRegistry.RELENTLESS_DARKNESS.get()) > 0 ? 3 : 1;
		}

		/**
		 * 暮光校准（{@code TWILIGHT_PERFECTION}）：满蓄时点亮 {@code PerfectShotTicks}（>0 时模型眼睛变红）。
		 * 原版这段写在 {@code DreadbowItem.inventoryTick} 的客户端分支里，被本系统接管后不再跑 ——
		 * 必须照抄：「到满蓄那一 tick 置 4 + 3×(等级−1)，使用中每 tick −1，松手清 0」。
		 * 改完要发 {@code UpdateItemTagMessage} 同步给服务端，否则服务端的装备同步包会把它盖掉。
		 */
		@Override
		public void afterClientUseTick(LivingEntity user, ItemStack stack, int useTime, int prevUseTime, boolean using) {
			int lvl = stack.getEnchantmentLevel(ACEnchantmentRegistry.TWILIGHT_PERFECTION.get());
			int pst = DreadbowItem.getPerfectShotTicks(stack);
			int next = pst;
			if (using) {
				if (pst > 0) next = pst - 1;
				if (lvl > 0 && useTime >= getMaxLoadTime(stack) && prevUseTime < getMaxLoadTime(stack)) {
					next = 4 + (lvl - 1) * 3;
				}
			} else {
				next = 0;
			}
			if (next != pst) {
				DreadbowItem.setPerfectShotTicks(stack, next);
				AlexsCaves.sendMSGToServer(new UpdateItemTagMessage(user.getId(), stack));
			}
		}
	};

	public static final UseTimeAnimation RAYGUN = new UseTimeAnimation() {
		@Override
		public int getUseTime(ItemStack stack) {
			return RaygunItem.getUseTime(stack);
		}

		@Override
		public void setUseTime(ItemStack stack, int value) {
			RaygunItem.setUseTime(stack, value);
		}

		@Override
		public int getMaxLoadTime(ItemStack stack) {
			return 5;
		}

		@Override
		public int getDecayStep(ItemStack stack) {
			return 1;
		}

		/**
		 * 射线枪的 tag（{@code ChargeUsed} / {@code RayX/Y/Z} / {@code UseTime}）本来就由<b>客户端</b>持有，
		 * 再靠 AC 的 {@code UpdateItemTagMessage} 推回服务端。服务端若也推进 {@code UseTime}，
		 * 就会与客户端推上来的 tag 判定不一致，每 tick 被装备同步包盖回去
		 * → 进度滞后、{@code PrevUseTime} 与 {@code UseTime} 被拉开，整条手臂高频抖动。
		 */
		@Override
		public boolean advanceOnServer(ItemStack stack) {
			return false;
		}

		/** 服务端 inventoryTick 里还有日光附魔（{@code SOLAR}）的被动掉充能，不能跳过。 */
		@Override
		public boolean tickInventoryOnServer(ItemStack stack) {
			return true;
		}
	};

	public static final UseTimeAnimation GALENA_GAUNTLET = new UseTimeAnimation() {
		@Override
		public int getUseTime(ItemStack stack) {
			return GalenaGauntletItem.getUseTime(stack);
		}

		@Override
		public void setUseTime(ItemStack stack, int value) {
			GalenaGauntletItem.setUseTime(stack, value);
		}

		@Override
		public int getMaxLoadTime(ItemStack stack) {
			return 5;
		}

		@Override
		public int getDecayStep(ItemStack stack) {
			return 1;
		}

		/**
		 * 护手的 {@code UseTime} 由<b>服务端</b>独占推进、客户端只读同步值。
		 * <p>
		 * 它没有实现 {@code UpdatesStackTags}，客户端写了也传不回服务端；而服务端的值每 tick
		 * 都参与装备同步比较，客户端本地写 → 判定不一致 → 被同步包盖回去 → 两个值反复拉开，
		 * 手指动画幅度 {@code openAmount = UseTime/5} 跟着乱跳。
		 */
		@Override
		public boolean writeOnClient(ItemStack stack) {
			return false;
		}
	};

}
