package dev.xkmc.cataclysm_mux;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static dev.xkmc.cataclysm_mux.CataclysmMux.LOGGER;

public class MWCataProxy {

	@Nullable
	public static AbstractArrow createGhostArrow(Level level, LivingEntity player, LivingEntity target) {
		try {
			return CataInterface.get().createGhostArrow(level, player, target);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return null;
	}

	@Nullable
	public static Entity createGhostStorm(LivingEntity user, Vec3 pos, Vec3 rot, LivingEntity target) {
		try {
			return CataInterface.get().createGhostStorm(user, pos, rot, target);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return null;
	}

	public static void shootLaserGatling(LivingEntity user, Vec3 vec3) {
		try {
			CataInterface.get().shootLaserGatling(user, vec3);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static @Nullable CataInterface.ProjectileData shootVoid(LivingEntity player) {
		try {
			return CataInterface.get().shootVoid(player);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return null;
	}

	public static int shootMissile(LivingEntity player, Vec3 dir) {
		return shootMissile(player, dir, player.position().add(0, player.getEyeHeight(), 0));
	}

	public static int shootMissile(LivingEntity player, Vec3 dir, Vec3 pos) {
		try {
			return CataInterface.get().shootMissile(player, dir, pos);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int spawnHalberd(LivingEntity player) {
		try {
			return CataInterface.get().spawnHalberd(player.position(), player, 0);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static void spawnHalberdCircle(LivingEntity user, Vec3 pos, int count, float radius, int delay) {
		try {
			CataInterface.get().spawnHalberdCircle(user, pos, count, radius, delay);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static void spawnWindmillHalberd(LivingEntity user, Vec3 pos, int branches, int perBranch, float initRadius, float radiusIncr, float curve, int delay) {
		try {
			CataInterface.get().spawnWindmillHalberd(user, pos, branches, perBranch, initRadius, radiusIncr, curve, delay);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}
	public static void spawnHalberdFan(LivingEntity user, Vec3 pos, float yaw, int distance, float spreadArc, int delay) {
		try {
			CataInterface.get().spawnHalberdFan(user, pos, yaw, distance, spreadArc, delay);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static void launchTornado(LivingEntity user, Vec3 dir) {
		try {
			CataInterface.get().launchTornado(user, dir);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static int spawnVortex(LivingEntity user, Vec3 pos) {
		try {
			return CataInterface.get().spawnVortex(user, pos);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int spawnVoidFangs(LivingEntity user, Vec3 dir) {
		try {
			return CataInterface.get().spawnVoidFangs(user, dir);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int infernalForge(LivingEntity user, LivingEntity target) {
		try {
			return CataInterface.get().infernalForge(user, target);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int ceraunus(Level level, LivingEntity user, LivingEntity target) {
		try {
			return CataInterface.get().ceraunus(level, user, target);
		} catch (Throwable ignored) {
		}
		return 20;
	}

	public static int astrape(Level level, LivingEntity user, LivingEntity target) {
		try {
			return CataInterface.get().astrape(level, user, target);
		} catch (Throwable ignored) {
		}
		return 20;
	}

	public static int astrape(Level level, LivingEntity user, LivingEntity target, float lateral) {
		try {
			return CataInterface.get().astrape(level, user, target, lateral);
		} catch (Throwable ignored) {
		}
		return 20;
	}

	public static @Nullable Projectile brontes(LivingEntity user, ItemStack stack, LivingEntity target) {
		try {
			return CataInterface.get().brontes(user, stack, target);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return null;
	}

	@Nullable
	public static Projectile coralSpear(LivingEntity user, Level level, ItemStack stack) {
		try {
			return CataInterface.get().coralSpear(user, level, stack);
		} catch (Throwable ignored) {
		}
		return null;
	}


	public static int annihilatorSlam(LivingEntity user) {
		try {
			return CataInterface.get().annihilatorSlam(user);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int immolatorStrike(LivingEntity user, boolean soul) {
		try {
			return CataInterface.get().immolatorStrike(user, soul);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int incineratorStrike(LivingEntity user, boolean soul) {
		try {
			return CataInterface.get().incineratorStrike(user, soul);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static void guardPull(LivingEntity user) {
		try {
			CataInterface.get().guardPull(user);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static int bulwarkBurst(LivingEntity user) {
		try {
			return CataInterface.get().bulwarkBurst(user);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int shootWitherHowitzer(LivingEntity user, Vec3 dir) {
		try {
			return CataInterface.get().shootWitherHowitzer(user, dir);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static int tidalTendon(LivingEntity user, LivingEntity target) {
		try {
			return CataInterface.get().tidalTendon(user, target);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
		return 20;
	}

	public static void ignisChargeFx(LivingEntity user, boolean soul, float radius) {
		try {
			CataInterface.get().ignisChargeFx(user, soul, radius);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static void soulRenderRush(LivingEntity user, int time) {
		try {
			CataInterface.get().soulRenderRush(user, time);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static void bulwarkParticles(LivingEntity user) {
		try {
			CataInterface.get().bulwarkParticles(user);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}

	public static void bulwarkImpactTick(LivingEntity user) {
		try {
			CataInterface.get().bulwarkImpactTick(user);
		} catch (Throwable e) {
			LOGGER.throwing(e);
		}
	}
}
