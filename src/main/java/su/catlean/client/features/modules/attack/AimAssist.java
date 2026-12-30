package su.catlean.client.features.modules.attack;

import kotlin.ranges.IntRange;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import su.catlean.api.data.Rotation;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.api.setting.SettingFactory;
import su.catlean.api.setting.settings.IntSetting;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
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
      if (!(target instanceof LivingEntity) || !((LivingEntity)target).isAlive() || ((LivingEntity)target).isInvisible()) return;
      if (MinecraftHolder.getLocalPlayer() == null || MinecraftHolder.getMinecraft().level == null) return;

      Rotation desired = Rotation.vectorUtil.computeRotation(target.getBoundingBox().getCenter());
      var player = MinecraftHolder.getLocalPlayer();
      int smooth = ((Number)smoothness.computeObject(this, null)).intValue();
      float factor = 1.0F / Math.max(1, smooth);

      float yaw = player.getYRot() + (desired.getAmount() - player.getYRot()) * factor;
      float pitch = player.getXRot() + (desired.getAmount2() - player.getXRot()) * factor;
      player.setYRot(yaw);
      player.setXRot(Math.max(-90.0F, Math.min(90.0F, pitch)));
      player.setYHeadRot(yaw);

   }
}
