package dev.xkmc.mob_weapon_api.registry;

import dev.xkmc.mob_weapon_api.api.projectile.UseTimeAnimation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * 登记「由 UseTime / PrevUseTime 驱动动画」的物品，供
 * {@link dev.xkmc.mob_weapon_api.util.UseTimeAnimationHandler} 统一推进。
 */
public class UseTimeAnimationRegistry {

	private static final Map<Item, UseTimeAnimation> MAP = new HashMap<>();

	public static void register(Item item, UseTimeAnimation animation) {
		MAP.put(item, animation);
	}

	@Nullable
	public static UseTimeAnimation get(ItemStack stack) {
		if (stack.isEmpty()) return null;
		return MAP.get(stack.getItem());
	}

	public static boolean isManaged(ItemStack stack) {
		return get(stack) != null;
	}

}
