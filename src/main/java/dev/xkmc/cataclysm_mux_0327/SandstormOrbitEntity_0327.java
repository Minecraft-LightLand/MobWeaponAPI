package dev.xkmc.cataclysm_mux_0327;

import com.github.L_Ender.cataclysm.entity.effect.Sandstorm_Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SandstormOrbitEntity_0327 extends Sandstorm_Entity {

	/**
	 * 距离增益：离目标每远一格提速 GAIN_PER_BLOCK 倍，最快 MAX_SPEED_GAIN 倍，
	 * 倍数为 1（即原始固定步长）时是最低速度。
	 */
	private static final float GAIN_PER_BLOCK = 0.15F;
	private static final float MAX_SPEED_GAIN = 8.0F;
	/**
	 * 归位插值比例，以及距离环位足够近时直接吸附，避免插值永远差一点点。
	 */
	private static final float RETURN_LERP = 0.25F;
	private static final double RETURN_SNAP_SQR = 0.01D;
	/**
	 * 垂直跟随速度相对水平步长的比例。
	 * <p>
	 * 沙暴只在水平面上飞行，高度应当「慢慢靠拢」而不是「瞬间贴上目标高度」：
	 * 目标站在高处时直接 setPos(y = target.y) 会让它竖直弹一下，看起来完全没有平面移动的平滑感。
	 */
	private static final double VERTICAL_RATIO = 0.5D;
	/**

	/**
	 * 归位后的半径档位，0 为最内侧。追踪目标期间保持在离开时的档位，回到施法者身边后按它归位。
	 */
	private int slot;
	private float baseRadius;
	private float speed;
	@Nullable
	private LivingEntity target;
	private float targetId = -1;
	/**
	 * 环绕跟随的实体；{@code null} 表示跟随 {@link #getCaster()}。
	 * <p>
	 * 乘客释放技能时两者不同：伤害归属是乘客（caster），但沙暴要绕着
	 * 实际在场的坐骑转，否则整圈沙暴会跟着乘客走。
	 */
	@Nullable
	private LivingEntity followTarget;

	public SandstormOrbitEntity_0327(Level worldIn, double x, double y, double z, int lifespan, float offset,
			LivingEntity casterIn, float radius, float speed) {
		super(worldIn, x, y, z, lifespan, offset, casterIn);
		this.baseRadius = radius;
		this.speed = speed;
	}

	public int getSlot() {
		return slot;
	}

	public void setBaseRadius(float baseRadius) {
		this.baseRadius = baseRadius;
	}

	public float getBaseRadius() {
		return baseRadius;
	}

	public float getSpeed() {
		return speed;
	}

	public void setSlot(int slot) {
		this.slot = slot;
	}

	/** 设置环绕跟随的实体（与伤害归属 caster 解耦）。 */
	public void setFollowTarget(@Nullable LivingEntity followTarget) {
		this.followTarget = followTarget;
	}

	@Nullable
	public LivingEntity getTarget() {
		if (target != null && target.isAlive() && target.isRemoved() == false) return target;
		return target = resolveTarget();
	}

	public void setTarget(@Nullable LivingEntity target) {
		this.target = target;
		this.targetId = target == null ? -1 : target.getId();
	}

	@Nullable
	private LivingEntity resolveTarget() {
		if (targetId < 0) return null;
		Entity found = level().getEntity((int) targetId);
		return found instanceof LivingEntity le ? le : null;
	}

	@Override
	protected void updateMotion() {
		LivingEntity owner = this.followTarget != null ? this.followTarget : this.getCaster();
		if (owner == null) return;
		LivingEntity chasing = getTarget();
		if (chasing != null) {
			seek(chasing);
			return;
		}
		orbit(owner);
	}

	/**
	 * 朝目标直线移动，越远越快，最慢就是原本的固定步长。到达目标身边后仍会继续贴着目标移动，
	 * 交给上层在目标失效时收回。
	 * <p>
	 * 水平与竖直分开推进：水平按平面距离算步长（高低差不抢速度），竖直按
	 * {@link #VERTICAL_RATIO} 限速靠拢，于是追有高低差的目标时也是平滑的平面移动，
	 * 而不是竖直瞬间跳变。
	 */
	private void seek(LivingEntity chasing) {
		Vec3 target = chasing.position();
		Vec3 cur = this.position();
		double dx = target.x - cur.x;
		double dz = target.z - cur.z;
		double dy = target.y - cur.y;
		// 水平步长按水平距离算：用 3D 距离会让高低差把水平速度抢光，看起来像在爬升而不是飞过去。
		double flat = Math.sqrt(dx * dx + dz * dz);
		float base = this.speed * 4.0F;
		float gain = Math.min(MAX_SPEED_GAIN, 1.0F + (float) flat * GAIN_PER_BLOCK);
		float step = (float) Math.min(flat, base * gain);
		if (flat > 1.0E-4D) {
			cur = cur.add(dx / flat * step, 0.0D, dz / flat * step);
		}
		// Y 单独限速跟随：目标有高低差时不再竖直瞬移，而是和水平一样逐步靠拢。
		double maxDy = Math.max(1.0E-3D, step * VERTICAL_RATIO);
		double ny = cur.y + Mth.clamp(dy, -maxDy, maxDy);
		this.setPos(cur.x, ny, cur.z);
	}

	/**
	 * 三层同心环，每环三个，沙暴在环上的相位由构造时传入的 offset 决定。
	 * 半径按环号递增，和原本近战模式的 4/8/12 一致；slot 是展平的下标，环号 = slot / 3。
	 * 归位时和追目标一样按速度飞回去，而不是插值瞬移——目标清空后不会瞬间贴回傀儡身边。
	 * 竖直方向同样按 {@link #VERTICAL_RATIO} 限速，不竖直瞬移。
	 */
	private void orbit(LivingEntity owner) {
		Vec3 center = owner.position();
		int ring = slot / 3;
		float radius = baseRadius + ring * 4.0F;
		float angle = this.tickCount * this.speed + this.getOffset();
		Vec3 spot = new Vec3(center.x + Math.cos(angle) * radius, center.y, center.z + Math.sin(angle) * radius);
		Vec3 cur = this.position();
		// 水平距离与竖直差分开算：混用 3D 距离会让高低差抢走水平速度，看起来像竖直弹跳。
		double dx = spot.x - cur.x;
		double dz = spot.z - cur.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		if (flat < 1.0E-2D) {
			// 已经停在环位上：只把高度平滑靠拢过去。
			double maxDyStop = Math.max(1.0E-3D, this.speed * 4.0F * VERTICAL_RATIO);
			double nyStop = cur.y + Mth.clamp(spot.y - cur.y, -maxDyStop, maxDyStop);
			this.setPos(cur.x, nyStop, cur.z);
			return;
		}
		float base = this.speed * 4.0F;
		float gain = Math.min(MAX_SPEED_GAIN, 1.0F + (float) flat * GAIN_PER_BLOCK);
		float step = (float) Math.min(flat, base * gain);
		Vec3 next = cur.add(dx / flat * step, 0.0D, dz / flat * step);
		// 同上：归位时 Y 也限速靠拢，不竖直瞬移。
		double maxDy = Math.max(1.0E-3D, step * VERTICAL_RATIO);
		double ny = cur.y + Mth.clamp(spot.y - cur.y, -maxDy, maxDy);
		this.setPos(next.x, ny, next.z);
	}

}
