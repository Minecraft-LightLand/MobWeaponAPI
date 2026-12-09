package dev.xkmc.mob_weapon_api.integration.alexscaves;

import com.github.alexmodguy.alexscaves.server.entity.item.DinosaurSpiritEntity;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@link SpiritOwnerProxy} 的客户端专属部分。
 * <p>
 * 客户端按 UUID 反查实体要用 {@link ClientLevel#entitiesForRendering()}，而 {@code ClientLevel}
 * 是 {@code net.minecraft.client.*}，专用服务端没有。所以这段逻辑必须放在这个
 * {@code @OnlyIn(Dist.CLIENT)} 类里，由 {@code SpiritOwnerProxy} 通过
 * {@code DistExecutor} 间接调用——否则服务端加载 {@code SpiritOwnerProxy} 时，
 * 校验 {@code instanceof ClientLevel} 会去解析客户端类，直接抛
 * {@code NoClassDefFoundError} 崩服。
 */
@OnlyIn(Dist.CLIENT)
public final class SpiritClient {

	/** 客户端缓存的真实 owner 实体，按 UUID 索引。 */
	private static final Map<UUID, Entity> CLIENT_OWNER = new HashMap<>();

	private SpiritClient() {
	}

	public static Player resolveClient(DinosaurSpiritEntity self, UUID uuid) {
		Level level = self.level();
		Player proxy = SpiritOwnerProxy.getOrCreate(level, uuid, self.blockPosition());
		// 客户端拿不到 owner 时不能把代理摆在龙灵自己的位置上：
		// DinosaurSpiritRenderer 会用 (playerPos - dinoPos) 算朝向来实现「潮汐锁定」，
		// 两者重合会让 atan2 恒为 0，龙灵就只会平移不会转。这里按 UUID 反查真实 owner。
		// 缓存找到的 owner：entitiesForRendering() 不保证每次都返回同一个集合，
		// 一旦某帧找不到就回退到龙灵自身坐标，朝向会瞬间跳一次，表现为抽搐。
		Entity owner = CLIENT_OWNER.get(uuid);
		if (owner == null || owner.isRemoved() || owner.level() != level) {
			owner = null;
			if (level instanceof ClientLevel clientLevel) {
				for (Entity entity : clientLevel.entitiesForRendering()) {
					if (entity.getUUID().equals(uuid)) {
						owner = entity;
						break;
					}
				}
			}
			if (owner != null) {
				CLIENT_OWNER.put(uuid, owner);
			}
		}
		if (owner != null) {
			proxy.tickCount = owner.tickCount;
			SpiritOwnerProxy.snapTo(proxy, owner.getX(), owner.getY(), owner.getZ());
		}
		// 找不到 owner 时保持代理上一次的位置，但必须把 old 对齐到当前位置：
		// 否则 xOld 和 getX() 停在两个不同的值上，渲染器每帧在两者之间插值，
		// 代理坐标会来回摆，龙灵朝向跟着抖。
		SpiritOwnerProxy.snapTo(proxy, proxy.getX(), proxy.getY(), proxy.getZ());
		if (!proxy.getMainHandItem().is(ACItemRegistry.EXTINCTION_SPEAR.get())) {
			proxy.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ACItemRegistry.EXTINCTION_SPEAR.get()));
		}
		if (!proxy.isUsingItem()) proxy.startUsingItem(InteractionHand.MAIN_HAND);
		return proxy;
	}

}
