// deobf by pusia
package su.catlean.client.features.modules.attack;

import kotlin.NoWhenBranchMatchedException;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.internal.MutablePropertyReference1Impl;
import kotlin.ranges.IntRange;
import kotlin.reflect.KProperty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import su.catlean.api.data.Rotation;
import su.catlean.api.event.events.network.ReceivePacket;
import su.catlean.api.event.events.network.SendPacket;
import su.catlean.api.event.events.player.PlayerUpdateEvent;
import su.catlean.api.setting.SettingFactory;
import su.catlean.api.setting.settings.BooleanSetting;
import su.catlean.api.setting.settings.EnumSetting;
import su.catlean.api.setting.settings.IntSetting;
import su.catlean.client.features.modules.Module;
import su.catlean.client.features.modules.SubCategories;
import su.catlean.client.services.PlayerPredictionService;
import su.catlean.client.services.RotationManager;
import su.catlean.gofra.Flow;
import su.catlean.utils.player.PlayerTargetUtil;

public final class BowAimbot extends Module {
   @NotNull
   public static final KProperty[] $$delegatedProperties = new KProperty[]{ new MutablePropertyReference1Impl(BowAimbot.class, "silent", "getSilent()Z", 0), new MutablePropertyReference1Impl(BowAimbot.class, "predict", "getPredict()Lsu/catlean/si;", 0), new MutablePropertyReference1Impl(BowAimbot.class, "predictTicks", "getPredictTicks()I", 0), new MutablePropertyReference1Impl(BowAimbot.class, "ignoreNaked", "getIgnoreNaked()Z", 0), new MutablePropertyReference1Impl(BowAimbot.class, "ignoreCreative", "getIgnoreCreative()Z", 0) };
   @NotNull
   public static final BowAimbot INSTANCE = new BowAimbot();
   @NotNull
   private static final BooleanSetting silent = SettingFactory.defaultImpl(INSTANCE, "silent", true, null, null, 12, null);
   @NotNull
   private static final EnumSetting predict = SettingFactory.defaultImpl(INSTANCE, "predict", BowAimbot.Predict.SMART, null, null, 12, null);
   @NotNull
   private static final IntSetting predictTicks = SettingFactory.defaultImpl(
      INSTANCE, "predict-ticks", 1, new IntRange(1, 20), null, () -> INSTANCE.getPredict() == BowAimbot.Predict.CUSTOM, 8, null
   );
   @NotNull
   private static final BooleanSetting ignoreNaked = SettingFactory.defaultImpl(INSTANCE, "ignore-naked", true, null, null, 12, null);
   @NotNull
   private static final BooleanSetting ignoreCreative = SettingFactory.defaultImpl(INSTANCE, "ignore-creative", true, null, null, 12, null);

   private BowAimbot() {
      super("aim-bow", SubCategories.getSubCategory2(), null, 4, null);
   }

   private final BowAimbot.Predict getPredict() {
      return (BowAimbot.Predict)predict.computeObject(this, $$delegatedProperties[1]);
   }

   private final int getPredictTicks() {
      return ((Number)predictTicks.computeObject(this, $$delegatedProperties[2])).intValue();
   }

   private final boolean getIgnoreNaked() {
      return (Boolean)ignoreNaked.computeObject(this, $$delegatedProperties[3]);
   }

   private final boolean getIgnoreCreative() {
      return (Boolean)ignoreCreative.computeObject(this, $$delegatedProperties[4]);
   }

   @Flow
   private final void onSendPacket(SendPacket sendPacket) {
      System.out.println(sendPacket.getPacket().getClass().getSimpleName());
   }

   @Flow
   private final void onReceivePacket(ReceivePacket receivePacket) {
      System.out.println(receivePacket.getPacket().getClass().getSimpleName());
   }

   @Flow
   private final void onPlayerUpdate(PlayerUpdateEvent playerUpdateEvent) {
      var mc = su.catlean.utils.MinecraftHolder.getMinecraft();
      var localPlayer = su.catlean.utils.MinecraftHolder.getLocalPlayer();
      if (localPlayer == null || mc.level == null) return;
      if (!(localPlayer.getMainHandItem().getItem() instanceof BowItem)
         && !(localPlayer.getOffhandItem().getItem() instanceof BowItem)) return;
      if (!localPlayer.isUsingItem() || !(localPlayer.getUseItem().getItem() instanceof BowItem)) return;

      boolean hasArrow = localPlayer.getAbilities().instabuild;
      for (int i = 0; i < localPlayer.getInventory().getContainerSize() && !hasArrow; i++) {
         hasArrow = localPlayer.getInventory().getItem(i).getItem() instanceof ArrowItem;
      }
      if (!hasArrow) return;

      Player target = PlayerTargetUtil.INSTANCE.computePlayer(256.0F, AutoCrystal.TargetSort.FOV, this.getIgnoreNaked(), this.getIgnoreCreative());
      if (target == null || !target.isAlive() || target.isInvisible()) return;

      float charge = BowItem.getPowerForTime(localPlayer.getTicksUsingItem());
      if (charge < 0.1F) return;
      double arrowSpeed = charge * 3.0;
      Vec3 eye = localPlayer.getEyePosition();

      // Prefer the center of the head for stable shots. Only fall back to
      // the dense scan when blocks hide that point (e.g. a player peeking).
      AABB box = target.getBoundingBox();
      double width = box.getXsize();
      double depth = box.getZsize();
      double height = box.getYsize();
      double centerX = (box.minX + box.maxX) * 0.5;
      double centerZ = (box.minZ + box.maxZ) * 0.5;
      Vec3 headCenter = new Vec3(centerX, box.minY + height * 0.90, centerZ);
      Vec3 visiblePoint = null;
      BlockHitResult centerHit = mc.level.clip(new ClipContext(
         eye, headCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, localPlayer
      ));
      if (centerHit.getType() == HitResult.Type.MISS) {
         visiblePoint = headCenter;
      } else {
         double bestScore = Double.MAX_VALUE;
         for (int yi = 0; yi <= 6; yi++) {
            double yFraction = 0.82 + yi * 0.025;
            double y = box.minY + height * yFraction;
            for (int xi = 0; xi <= 8; xi++) {
               double x = box.minX + width * (0.06 + xi * 0.11);
               for (int zi = 0; zi <= 8; zi++) {
                  double z = box.minZ + depth * (0.06 + zi * 0.11);
                  Vec3 point = new Vec3(x, y, z);
                  BlockHitResult hit = mc.level.clip(new ClipContext(
                     eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, localPlayer
                  ));
                  if (hit.getType() == HitResult.Type.MISS) {
                     // Prefer points near the head center, not whichever edge
                     // happens to be closest to the camera.
                     double dx = (x - centerX) / Math.max(0.001, width);
                     double dz = (z - centerZ) / Math.max(0.001, depth);
                     double dy = yFraction - 0.90;
                     double score = dx * dx + dz * dz + dy * dy * 2.0;
                     if (score < bestScore) {
                        bestScore = score;
                        visiblePoint = point;
                     }
                  }
               }
            }
         }
      }
      // Never aim through a block if no part of the head is visible.
      if (visiblePoint == null) return;

      Vec3 velocity = target.getDeltaMovement();
      // Ignore tiny residual physics motion; it otherwise creates visible
      // sideways/downward lead even when the target is standing still.
      if (velocity.horizontalDistanceSqr() < 0.0004 && Math.abs(velocity.y) < 0.02) {
         velocity = Vec3.ZERO;
      }
      Vec3 predicted = visiblePoint;
      float pitch = 0.0F;
      float yaw = 0.0F;

      // Solve the actual Minecraft arrow trajectory (drag + gravity) instead
      // of the drag-free parabola. Drag makes the old solution aim too low,
      // especially when the target is significantly above the shooter.
      Vec3 predicted = visiblePoint;
      float yaw = 0.0F;
      float pitch = 0.0F;

      for (int iteration = 0; iteration < 4; iteration++) {
         double dx = predicted.x - eye.x;
         double dz = predicted.z - eye.z;
         double horizontal = Math.sqrt(dx * dx + dz * dz);
         double dy = predicted.y - eye.y;
         yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);

         double bestError = Double.MAX_VALUE;
         double bestElevation = 0.0;
         double bestFlightTicks = 0.0;
         for (int angleStep = -300; angleStep <= 800; angleStep++) {
            double elevation = angleStep * 0.1;
            double radians = Math.toRadians(elevation);
            double vx = arrowSpeed * Math.cos(radians);
            double vy = arrowSpeed * Math.sin(radians);
            double travelled = 0.0;
            double projectileY = 0.0;
            double previousTravelled = 0.0;
            double previousY = 0.0;
            for (int tick = 1; tick <= 200; tick++) {
               previousTravelled = travelled;
               previousY = projectileY;
               travelled += vx;
               projectileY += vy;
               vx *= 0.99;
               vy = vy * 0.99 - 0.05;
               if (travelled >= horizontal) {
                  double fraction = (horizontal - previousTravelled) / Math.max(1.0E-6, travelled - previousTravelled);
                  double impactY = previousY + (projectileY - previousY) * fraction;
                  double error = Math.abs(impactY - dy);
                  if (error < bestError) {
                     bestError = error;
                     bestElevation = elevation;
                     bestFlightTicks = tick - 1 + fraction;
                  }
                  break;
               }
            }
         }
         pitch = (float)-bestElevation;
         predicted = visiblePoint.add(
            velocity.x * bestFlightTicks,
            velocity.y * bestFlightTicks,
            velocity.z * bestFlightTicks
         );
      }

      // Re-solve once for the final predicted target position.
      double dx = predicted.x - eye.x;
      double dz = predicted.z - eye.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      double dy = predicted.y - eye.y;
      yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
      double bestError = Double.MAX_VALUE;
      double bestElevation = 0.0;
      for (int angleStep = -300; angleStep <= 800; angleStep++) {
         double elevation = angleStep * 0.1;
         double radians = Math.toRadians(elevation);
         double vx = arrowSpeed * Math.cos(radians);
         double vy = arrowSpeed * Math.sin(radians);
         double travelled = 0.0;
         double projectileY = 0.0;
         double previousTravelled = 0.0;
         double previousY = 0.0;
         for (int tick = 1; tick <= 200; tick++) {
            previousTravelled = travelled;
            previousY = projectileY;
            travelled += vx;
            projectileY += vy;
            vx *= 0.99;
            vy = vy * 0.99 - 0.05;
            if (travelled >= horizontal) {
               double fraction = (horizontal - previousTravelled) / Math.max(1.0E-6, travelled - previousTravelled);
               double impactY = previousY + (projectileY - previousY) * fraction;
               double error = Math.abs(impactY - dy);
               if (error < bestError) {
                  bestError = error;
                  bestElevation = elevation;
               }
               break;
            }
         }
      }
      pitch = (float)-bestElevation;

      RotationManager.defaultImpl(
         RotationManager.INSTANCE,
         new Rotation(yaw, pitch, false, null, 12, null),
         0,
         2,
         null
      );
   }

   static {
   }

   public static enum Predict {
      SMART,
      CUSTOM,
      OFF;

      private static final BowAimbot.Predict[] predicts = $values();
      private static final EnumEntries<BowAimbot.Predict> enumEntries = EnumEntriesKt.enumEntries(predicts);

      private Predict() {
      }

      @NotNull
      public static EnumEntries<BowAimbot.Predict> getEnumEntries() {
         return enumEntries;
      }

      private static final BowAimbot.Predict[] $values() {
         return new BowAimbot.Predict[]{SMART, CUSTOM, OFF};
      }
   }

   public static final class WhenMappings {
      public static final int[] values;

      static {
         Module[] modules = new Module[1];
         int[] values2 = new int[BowAimbot.Predict.values().length];

         try {
            values2[BowAimbot.Predict.SMART.ordinal()] = 1;
         } catch (NoSuchFieldError exception) {
         }

         try {
            values2[BowAimbot.Predict.CUSTOM.ordinal()] = 2;
         } catch (NoSuchFieldError exception2) {
         }

         try {
            values2[BowAimbot.Predict.OFF.ordinal()] = 3;
         } catch (NoSuchFieldError exception3) {
         }

         values = values2;
      }
   }
}