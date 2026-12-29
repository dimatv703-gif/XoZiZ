package dev.dimatv703.zizaclient.addon

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.PlayerModelPart
import su.zizaclient.api.addon.feature.AddonModule
import su.zizaclient.api.event.events.player.PlayerUpdateEvent
import su.zizaclient.gofra.Flow
import kotlin.random.Random

private fun syncClientOptions() {
    Minecraft.getInstance().options.broadcastOptions()
}

object TwerkModule : AddonModule("twerk", "misc", listOf("dance")) {
    private var delay by setting("Delay", 2, 1..20)
    private var ticks = 0
    private var previousSneakState = false

    override fun onEnable() {
        val mc = Minecraft.getInstance()
        previousSneakState = mc.options.keyShift.isDown
        ticks = 0
    }

    override fun onDisable() {
        Minecraft.getInstance().options.keyShift.setDown(previousSneakState)
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.level == null) return
        ticks++
        mc.options.keyShift.setDown((ticks / delay) % 2 == 0)
    }
}

object SkinDerpModule : AddonModule("skin-derp", "misc", listOf("skinderp")) {
    private var delay by setting("Delay", 2, 0..20)
    private var sync by setting("Sync", false)
    private var ticks = 0
    private var previousParts: Set<PlayerModelPart> = emptySet()

    override fun onEnable() {
        val mc = Minecraft.getInstance()
        previousParts = PlayerModelPart.values().filter { mc.options.isModelPartEnabled(it) }.toSet()
        ticks = 0
    }

    override fun onDisable() {
        val options = Minecraft.getInstance().options
        PlayerModelPart.values().forEach { part -> options.setModelPart(part, part in previousParts) }
        syncClientOptions()
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.level == null) return
        ticks++
        val interval = delay.coerceAtLeast(1)
        if (ticks % interval != 0) return

        val parts = PlayerModelPart.values()
        if (sync) {
            val enabled = parts.any { mc.options.isModelPartEnabled(it) }
            parts.forEach { mc.options.setModelPart(it, !enabled) }
        } else {
            parts.forEach { part -> mc.options.setModelPart(part, Random.nextBoolean()) }
        }
        syncClientOptions()
    }
}

object DerpModule : AddonModule("derp-module", "misc", listOf("derp", "head-derp")) {
    private var delay by setting("Delay", 2, 1..20)
    private var randomPitch by setting("RandomPitch", true)
    // Keep Derp active while sprinting; local movement continues using the real camera yaw.
    private var notDuringSprint by setting("NotDuringSprint", false)
    private var ticks = 0

    @JvmField @Volatile var enabledForPackets = false
    @JvmField @Volatile var spoofYaw = 0f
    @JvmField @Volatile var spoofPitch = 0f

    override fun onEnable() {
        val player = Minecraft.getInstance().player
        spoofYaw = player?.yRot ?: 0f
        spoofPitch = player?.xRot ?: 0f
        ticks = 0
        enabledForPackets = true
    }

    override fun onDisable() {
        enabledForPackets = false
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null) return
        if (notDuringSprint && (mc.options.keySprint.isDown || player.isSprinting)) return

        ticks++
        if (ticks % delay != 0) return

        spoofYaw = Random.nextFloat() * 360f - 180f
        spoofPitch = if (randomPitch) Random.nextFloat() * 180f - 90f else player.xRot
    }
}

object HandDerpModule : AddonModule("hand-derp-module", "misc", listOf("hand-derp", "handderp")) {
    private var delay by setting("Delay", 5, 1..40)
    private var ticks = 0
    private var originalHand: net.minecraft.world.entity.HumanoidArm? = null

    override fun onEnable() {
        val options = Minecraft.getInstance().options
        originalHand = options.mainHand().get()
        ticks = 0
    }

    override fun onDisable() {
        val options = Minecraft.getInstance().options
        originalHand?.let { options.mainHand().set(it) }
        syncClientOptions()
        originalHand = null
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.level == null) return
        ticks++
        if (ticks % delay != 0) return

        val hand = mc.options.mainHand()
        hand.set(
            if (hand.get() == net.minecraft.world.entity.HumanoidArm.RIGHT)
                net.minecraft.world.entity.HumanoidArm.LEFT
            else
                net.minecraft.world.entity.HumanoidArm.RIGHT
        )
        syncClientOptions()
    }
}
