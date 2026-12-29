package dev.dimatv703.zizaclient.addon

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Monster
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ShieldItem
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket
import net.minecraft.world.InteractionHand
import su.zizaclient.api.addon.feature.AddonModule
import su.zizaclient.api.event.events.player.PlayerUpdateEvent
import su.zizaclient.gofra.Flow
import kotlin.math.atan2
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

object AuraZModule : AddonModule("auraZ", "misc", listOf("auraz", "aura-z", "killaura")) {
    private var range by setting("Range", 3.1f, 1.0f..6.0f)
    private var throughWallsRange by setting("ThroughWallsRange", 3.1f, 0.0f..6.0f)
    private var fov by setting("FOV", 180, 1..180)
    private var rotationMode by setting("RotationMode", RotationMode.INTERACT)
    private var interactTicks by setting("InteractTicks", 3, 1..10)
    private var smartCrit by setting("SmartCrit", true)
    private var shieldBreaker by setting("ShieldBreaker", true)
    private var oldDelay by setting("OldDelay", false)
    private var oldDelayMinCps by setting("OldDelayMinCPS", 7, 1..20)
    private var oldDelayMaxCps by setting("OldDelayMaxCPS", 12, 1..20)
    private var esp by setting("ESP", EspMode.NURIK_ZAPEN)
    private var sort by setting("Sort", TargetSort.LOWEST_DISTANCE)
    private var lockTarget by setting("LockTarget", true)
    private var elytraTarget by setting("ElytraTarget", true)

    // Advanced and Targets are independent switches; their child options remain simple CatLean settings.
    private var advanced by setting("Advanced", false)
    private var targetsEnabled by setting("Targets", true)
    private var pauseInInventory by setting("PauseInInventory", true)
    private var dropSprint by setting("DropSprint", false)
    private var players by setting("TargetsPlayers", true)
    private var mobs by setting("TargetsMobs", true)
    private var animals by setting("TargetsAnimals", true)
    private var villagers by setting("TargetsVillagers", true)
    private var slimes by setting("TargetsSlimes", true)
    private var hostiles by setting("TargetsHostiles", true)
    private var ignoreInvisible by setting("TargetsIgnoreInvisible", false)
    private var ignoreCreative by setting("TargetsIgnoreCreative", true)

    private var target: LivingEntity? = null
    private var interactCountdown = 0
    private var attackDelay = 0
    private var oldDelayTicks = 0
    private var glowingTarget: LivingEntity? = null
    private var packetRotationActive = false
    private var packetYaw = 0.0f
    private var packetPitch = 0.0f
    private var pendingAttackTarget: LivingEntity? = null

    override fun onEnable() {
        target = null
        interactCountdown = 0
        attackDelay = 0
        oldDelayTicks = 0
        glowingTarget = null
        packetRotationActive = false
        pendingAttackTarget = null
    }

    override fun onDisable() {
        glowingTarget?.setGlowingTag(false)
        glowingTarget = null
        target = null
        interactCountdown = 0
        attackDelay = 0
        oldDelayTicks = 0
        packetRotationActive = false
        pendingAttackTarget = null
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val level = mc.level ?: return
        packetRotationActive = false

        // Clear last tick's spoof before computing the next one; vanilla will send the real view angles unless a new hit is queued.

        if (attackDelay > 0) attackDelay--
        if (oldDelayTicks > 0) oldDelayTicks--
        if (interactCountdown > 0) interactCountdown--

        if (advanced && pauseInInventory && player.containerMenu != player.inventoryMenu) {
            clearTarget()
            return
        }

        val current = target
        val candidate = findTarget(player, level.entitiesForRendering().filterIsInstance<LivingEntity>())
        target = if (lockTarget && current != null && isValidTarget(player, current)) current else candidate

        val victim = target
        if (victim == null) {
            clearTarget()
            return
        }

        updateEsp(victim)
        if (rotationMode == RotationMode.INTERACT && interactCountdown > 0) {
            val heldRotation = getRotation(player, victim)
            packetYaw = heldRotation.first
            packetPitch = heldRotation.second
            packetRotationActive = true
        }

        val distance = player.distanceTo(victim)
        val maxRange = if (player.isFallFlying && elytraTarget) range else range
        if (distance > maxRange) return
        if (smartCrit && !canSmartCrit(player)) return
        if (attackDelay > 0 || (!oldDelay && player.getAttackStrengthScale(0.0f) < 1.0f)) return
        if (oldDelay && oldDelayTicks > 0) return

        val rotation = getRotation(player, victim)
        packetYaw = rotation.first
        packetPitch = rotation.second
        packetRotationActive = true
        pendingAttackTarget = victim
    }

    @JvmStatic
    fun packetYawOrNull(): Float? = if (packetRotationActive) packetYaw else null

    @JvmStatic
    fun packetPitchOrNull(): Float? = if (packetRotationActive) packetPitch else null

    @JvmStatic
    fun onMovementPacketSent() {
        val victim = pendingAttackTarget ?: return
        pendingAttackTarget = null
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (!victim.isAlive || victim.isRemoved || player.distanceTo(victim) > range) return
        if (advanced && dropSprint && player.isSprinting) player.isSprinting = false
        if (!(shieldBreaker && tryShieldBreak(player, victim))) {
            mc.gameMode?.attack(player, victim)
            player.swing(InteractionHand.MAIN_HAND)
        }
        attackDelay = if (oldDelay) 0 else 1
        oldDelayTicks = if (oldDelay) {
            val low = oldDelayMinCps.coerceAtMost(oldDelayMaxCps).coerceAtLeast(1)
            val high = oldDelayMaxCps.coerceAtLeast(oldDelayMinCps)
            (20f / Random.nextInt(low, high + 1)).toInt().coerceAtLeast(1)
        } else 0
        interactCountdown = interactTicks
    }

    private fun findTarget(player: Player, entities: Iterable<LivingEntity>): LivingEntity? {
        val candidates = entities.filter { it !== player && isValidTarget(player, it) }
        return when (sort) {
            TargetSort.LOWEST_DISTANCE -> candidates.minByOrNull { player.distanceToSqr(it) }
            TargetSort.HIGHEST_DISTANCE -> candidates.maxByOrNull { player.distanceToSqr(it) }
            TargetSort.LOWEST_HEALTH -> candidates.minByOrNull { it.health + it.absorptionAmount }
            TargetSort.HIGHEST_HEALTH -> candidates.maxByOrNull { it.health + it.absorptionAmount }
            TargetSort.FOV -> candidates.minByOrNull { fovDifference(player, it) }
        }
    }

    private fun isValidTarget(player: Player, entity: LivingEntity): Boolean {
        if (!entity.isAlive || entity.isRemoved) return false
        if (entity is Player) {
            if (!players || entity.isCreative && ignoreCreative || entity.isInvisible && ignoreInvisible) return false
        } else {
            val entityTypeName = entity.javaClass.simpleName
            if (entityTypeName.contains("Villager") && !villagers) return false
            if (entityTypeName.contains("Slime") && !slimes) return false
            if (entity is Animal && !animals) return false
            if (entity is Monster && !hostiles) return false
            if (!entityTypeName.contains("Villager") && !entityTypeName.contains("Slime") && entity !is Animal && entity !is Monster && !mobs) return false
        }

        val distance = player.distanceTo(entity)
        val allowedRange = if (player.hasLineOfSight(entity)) range else throughWallsRange
        if (distance > allowedRange) return false
        return fovDifference(player, entity) <= fov / 2.0
    }

    private fun fovDifference(player: Player, entity: LivingEntity): Double {
        val dx = entity.x - player.x
        val dz = entity.z - player.z
        val targetYaw = Math.toDegrees(atan2(dz, dx)) - 90.0
        var difference = (targetYaw - player.yRot) % 360.0
        if (difference > 180.0) difference -= 360.0
        if (difference < -180.0) difference += 360.0
        return abs(difference)
    }

    private fun getRotation(player: Player, entity: LivingEntity): Pair<Float, Float> {
        val dx = entity.x - player.x
        val dz = entity.z - player.z
        val dy = entity.eyeY - player.eyeY
        val horizontal = sqrt(dx * dx + dz * dz)
        val yaw = Math.toDegrees(atan2(dz, dx)) - 90.0
        val pitch = -Math.toDegrees(atan2(dy, horizontal))
        return yaw.toFloat() to pitch.toFloat().coerceIn(-90.0f, 90.0f)
    }

    private fun canSmartCrit(player: Player): Boolean {
        if (player.isInWater || player.isInLava || player.isFallFlying) return true
        return !player.onGround() && player.fallDistance > 0.08f && !player.isSprinting
    }

    private fun tryShieldBreak(player: Player, victim: LivingEntity): Boolean {
        if (victim !is Player || !victim.isBlocking) return false
        if (!victim.useItem.item.let { it is ShieldItem }) return false
        val inventory = player.inventory
        val axeSlot = (0..8).firstOrNull { inventory.getItem(it).item is AxeItem } ?: return false
        val previousSlot = inventory.selectedSlot
        inventory.selectedSlot = axeSlot
        Minecraft.getInstance().player?.connection?.send(ServerboundSetCarriedItemPacket(axeSlot))
        Minecraft.getInstance().gameMode?.attack(player, victim)
        player.swing(InteractionHand.MAIN_HAND)
        inventory.selectedSlot = previousSlot
        Minecraft.getInstance().player?.connection?.send(ServerboundSetCarriedItemPacket(previousSlot))
        return true
    }

    private fun updateEsp(victim: LivingEntity) {
        if (glowingTarget !== victim) {
            glowingTarget?.setGlowingTag(false)
            glowingTarget = null
        }
        if (esp == EspMode.NURIK_ZAPEN) {
            victim.setGlowingTag(true)
            glowingTarget = victim
        } else {
            victim.setGlowingTag(false)
            glowingTarget = null
        }
    }

    private fun clearTarget() {
        glowingTarget?.setGlowingTag(false)
        glowingTarget = null
        target = null
        interactCountdown = 0
    }

    private enum class RotationMode { INTERACT, TRACK }
    private enum class EspMode { OFF, NURIK_ZAPEN }
    private enum class TargetSort { LOWEST_DISTANCE, HIGHEST_DISTANCE, LOWEST_HEALTH, HIGHEST_HEALTH, FOV }
}
