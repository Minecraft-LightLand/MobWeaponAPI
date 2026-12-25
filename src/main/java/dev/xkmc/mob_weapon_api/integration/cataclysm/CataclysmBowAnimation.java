package dev.xkmc.mob_weapon_api.integration.cataclysm;

import com.github.L_Ender.cataclysm.items.Cursed_bow;
import com.github.L_Ender.cataclysm.items.Wrath_of_the_desert;
import dev.xkmc.mob_weapon_api.api.projectile.UseTimeAnimation;
import net.minecraft.world.item.ItemStack;

import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

/**
 * 灾变弓（Cursed_bow / Wrath_of_the_desert）的拉弓动画：进度存在 {@code UseTime} / {@code PrevUseTime}
 * 两个 NBT 上，模型用 {@code getLerpedUseTime(stack, partialTicks)} 插值。
 * <p>
 * 原版 {@code inventoryTick} 的推进只在<b>客户端</b>分支（{@code level.isClientSide}）里，
 * 而非玩家的生物根本没有 inventory tick → 这两把弓在非玩家生物手里的拉弓动画永远卡住。
 * 这里把读取/写入交给 {@link dev.xkmc.mob_weapon_api.util.UseTimeAnimationHandler} 统一处理，
 * 让所有持有它的生物（傀儡、女仆或任意经过 MobWeaponAPI 的生物）都能正常播放。
 */
public class CataclysmBowAnimation implements UseTimeAnimation {

	public static final UseTimeAnimation CURSED_BOW = new CataclysmBowAnimation(Cursed_bow::getUseTime, Cursed_bow::setUseTime);
	public static final UseTimeAnimation WRATH_OF_THE_DESERT = new CataclysmBowAnimation(Wrath_of_the_desert::getUseTime, Wrath_of_the_desert::setUseTime);

	private final ToIntFunction<ItemStack> getter;
	private final ObjIntConsumer<ItemStack> setter;

	private CataclysmBowAnimation(ToIntFunction<ItemStack> getter, ObjIntConsumer<ItemStack> setter) {
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public int getUseTime(ItemStack stack) {
		return getter.applyAsInt(stack);
	}

	@Override
	public void setUseTime(ItemStack stack, int value) {
		setter.accept(stack, value);
	}

	@Override
	public int getMaxLoadTime(ItemStack stack) {
		return 20;
	}

}
