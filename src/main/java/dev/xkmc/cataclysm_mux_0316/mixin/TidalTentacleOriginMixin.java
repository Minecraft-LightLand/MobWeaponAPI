package dev.xkmc.cataclysm_mux_0316.mixin;

import com.github.L_Ender.cataclysm.entity.projectile.Tidal_Tentacle_Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 潮汐利爪触手的「起点」由渲染器决定，不是实体坐标。
 * <p>
 * {@code Tidal_Tentacle_Renderer#render} 用 {@code getPositionOfPriorMob(segment, fromEntity, pt).subtract(段坐标)}
 * 算出相对向量，也就是说触手一定从 <b>fromEntity 身上</b>伸出来；
 * 而 {@code getPositionOfPriorMob} 只对 {@link Player} 做了手臂偏移，其它实体直接返回脚下坐标
 * —— 所以傀儡无论把 segment 摆在哪，触手都从脚下（裆部）冒出来。
 * <p>
 * 这里给非玩家生物补一段手臂高度的偏移。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.client.render.entity.Tidal_Tentacle_Renderer")
public class TidalTentacleOriginMixin {

	@Inject(method = "getPositionOfPriorMob", at = @At("RETURN"), cancellable = true, require = 0)
	private void cataclysm_mux_0316$armOrigin(Tidal_Tentacle_Entity segment, Entity mob, float partialTicks,
			CallbackInfoReturnable<Vec3> cir) {
		if (!(mob instanceof LivingEntity le) || mob instanceof Player) return;
		// 与 MG 的 RaygunGunOffsetMixin 同一套枪口算法：本地坐标 (右/左, 身高倍率, 0) 绕身体朝向旋转，
		// 再沿视线前伸一点。射线枪在 1.05 倍身高（对准模型握枪高度），触手要低得多。
		//
		// 不乘体型倍率：getBbWidth() 是注册时写死的常量，乘上 getScale() 会让大型傀儡的触手
		// 从身体外侧很远的地方冒出来（比模型还宽），观感反而更差。
		int side = 1; // 右手
		float yBodyRot = Mth.lerp(partialTicks, le.yBodyRotO, le.yBodyRot);
		Vec3 offset = new Vec3(le.getBbWidth() * -0.5F * side, le.getBbHeight() * 0.35F, 0)
				.yRot((float) Math.toRadians(-yBodyRot));
		Vec3 forward = le.getViewVector(partialTicks).normalize().scale(0.6F);
		Vec3 base = new Vec3(le.getX(), le.getY(), le.getZ());
		cir.setReturnValue(base.add(offset).add(forward));
	}
}
