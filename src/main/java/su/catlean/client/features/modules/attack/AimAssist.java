package su.catlean.client.features.modules.attack;

import kotlin.ranges.IntRange;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import su.catlean.api.data.Rotation;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.api.setting.SettingFactory;
import su.catlean.api.setting.settings.IntSetting;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
import su.catlean.client.services.RotationManager;
import su.catlean.gofra.Flow;
import su.catlean.utils.MinecraftHolder;

/** Smoothly assists Aura by following only Aura's current target. */
public final class AimAssist extends Module {
   public static final AimAssist INSTANCE = new AimAssist();

   private static final IntSetting smoothness = SettingFactory.defaultImpl(
      INSTANCE, "smoothness", 4, new IntRange(1, 10), null, null, 24, null
   );

   private AimAssist() {
      super("aim-assist", SubCategories.getSubCategory2(), null, 4, null);
   }

   @Flow
   private void onPlayerUpdate(PlayerUpdateEvent event) {
      if (!Aura.INSTANCE.getEnabled()) return;

      Entity target = Aura.INSTANCE.getEntity();
      if (!(target instanceof LivingEntity) || !((LivingEntity)target).isAlive()) return;
      if (MinecraftHolder.getLocalPlayer() == null || MinecraftHolder.getMinecraft().level == null) return;

      Rotation desired = Rotation.vectorUtil.computeRotation(target.getBoundingBox().getCenter());
      float currentYaw = MinecraftHolder.getLocalPlayer().getYRot();
      float currentPitch = MinecraftHolder.getLocalPlayer().getXRot();
      int smooth = ((Number)smoothness.computeObject(this, null)).intValue();
      float factor = 1.0F / Math.max(1, smooth);

      float yaw = currentYaw + Mth.wrapDegrees(desired.getAmount() - currentYaw) * factor;
      float pitch = currentPitch + (desired.getAmount2() - currentPitch) * factor;
      pitch = Mth.clamp(pitch, -90.0F, 90.0F);

      RotationManager.defaultImpl(
         RotationManager.INSTANCE,
         new Rotation(yaw, pitch, false, null, 12, null),
         160,
         0,
         null
      );
   }
}
