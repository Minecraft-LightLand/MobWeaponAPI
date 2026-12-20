package dev.xkmc.mob_weapon_api.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WeaponUtil {

	/**
	 * Returns the attack damage if user switch from ItemStack denoted by remove to ItemStack denoted by stack
	 */
	public static double getWeaponAttack(AttributeInstance attr, ItemStack stack, LivingEntity le, ItemStack remove) {
		double base = attr.getBaseValue();
		Set<ResourceLocation> old = new HashSet<>();
		collectDamageModifierIds(remove, old);
		double add = 0, multBase = 1, multTotal = 1;
		for (var e : attr.getModifiers()) {
			if (old.contains(e.id())) continue;
			switch (e.operation()) {
				case ADD_VALUE -> add += e.amount();
				case ADD_MULTIPLIED_BASE -> multBase += e.amount();
				case ADD_MULTIPLIED_TOTAL -> multTotal *= 1 + e.amount();
			}
		}
		List<AttributeModifier> item = new ArrayList<>();
		collectDamageModifiers(stack, item);
		for (var e : item) {
			switch (e.operation()) {
				case ADD_VALUE -> add += e.amount();
				case ADD_MULTIPLIED_BASE -> multBase += e.amount();
				case ADD_MULTIPLIED_TOTAL -> multTotal *= 1 + e.amount();
			}
		}
		return (base + add) * multBase * multTotal;
	}

	private static void collectDamageModifierIds(ItemStack stack, Set<ResourceLocation> out) {
		stack.getAttributeModifiers().forEach(EquipmentSlot.MAINHAND, (attr, mod) -> {
			if (attr.value() == Attributes.ATTACK_DAMAGE.value()) out.add(mod.id());
		});
	}

	private static void collectDamageModifiers(ItemStack stack, List<AttributeModifier> out) {
		stack.getAttributeModifiers().forEach(EquipmentSlot.MAINHAND, (attr, mod) -> {
			if (attr.value() == Attributes.ATTACK_DAMAGE.value()) out.add(mod);
		});
	}

	public static boolean isBetterWeapon(LivingEntity le, ItemStack stack, ItemStack prev) {
		var attr = le.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attr == null) return false;
		double current = attr.getValue();
		double next = getWeaponAttack(attr, stack, le, prev);
		return next > current;
	}

}
