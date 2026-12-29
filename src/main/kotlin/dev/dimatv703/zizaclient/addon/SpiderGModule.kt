package dev.dimatv703.zizaclient.addon

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import su.zizaclient.api.addon.feature.AddonModule
import su.zizaclient.api.event.events.player.PlayerUpdateEvent
import su.zizaclient.gofra.Flow

object SpiderGModule : AddonModule("spider-g", "misc", listOf("spiderg", "spider")) {
    private var motionY by setting("MotionY", 0.30f, 0.05f..1.0f)
    private var placeSlime by setting("PlaceSlime", true)
    private var placeDelay by setting("PlaceDelay", 50, 50..1000)

    private var lastPlaceAt = 0L

    override fun onEnable() {
        lastPlaceAt = 0L
    }

    override fun onDisable() {
        lastPlaceAt = 0L
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val level = mc.level ?: return
        if (!player.horizontalCollision) return

        val nearSlime = isNearSlimeBlock(player.blockPosition(), level)
        val current = player.deltaMovement
        player.deltaMovement = Vec3(current.x, if (nearSlime) 0.45 else motionY.toDouble(), current.z)

        if (placeSlime && System.currentTimeMillis() - lastPlaceAt >= placeDelay.toLong()) {
            placeSlimeBlock()
            lastPlaceAt = System.currentTimeMillis()
        }
    }

    private fun isNearSlimeBlock(origin: BlockPos, level: Level): Boolean {
        for (x in -2..2) {
            for (y in -1..2) {
                for (z in -2..2) {
                    if (level.getBlockState(origin.offset(x, y, z)).block == Blocks.SLIME_BLOCK) return true
                }
            }
        }
        return false
    }

    private fun placeSlimeBlock() {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        val level = mc.level ?: return
        val gameMode = mc.gameMode ?: return

        val inventory = player.inventory
        val slimeSlot = (0..8).firstOrNull { inventory.getItem(it).item == Items.SLIME_BLOCK } ?: return
        val previousSlot = inventory.selectedSlot
        inventory.selectedSlot = slimeSlot

        try {
            val target = getOptimalSlimePosition(player.blockPosition(), player.lookAngle, level) ?: return
            val neighborDirection = Direction.values().firstOrNull { direction ->
                !level.getBlockState(target.relative(direction)).isAir
            } ?: return
            val neighbor = target.relative(neighborDirection)
            val hitLocation = Vec3(
                neighbor.x + 0.5 - neighborDirection.stepX * 0.5,
                neighbor.y + 0.5 - neighborDirection.stepY * 0.5,
                neighbor.z + 0.5 - neighborDirection.stepZ * 0.5
            )
            val hit = BlockHitResult(hitLocation, neighborDirection.opposite, neighbor, false)
            gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit)
            player.swing(InteractionHand.MAIN_HAND)
        } finally {
            inventory.selectedSlot = previousSlot
        }
    }

    private fun getOptimalSlimePosition(playerPos: BlockPos, look: Vec3, level: Level): BlockPos? {
        var offsetX = when {
            look.x > 0.5 -> 1
            look.x < -0.5 -> -1
            else -> 0
        }
        val offsetZ = when {
            look.z > 0.5 -> 1
            look.z < -0.5 -> -1
            else -> 0
        }
        if (offsetX == 0 && offsetZ == 0) offsetX = if (look.x > 0.0) 1 else -1

        for (yOffset in 0..2) {
            val candidate = playerPos.offset(offsetX, yOffset, offsetZ)
            if (level.getBlockState(candidate).isAir &&
                (!level.getBlockState(candidate.below()).isAir || yOffset == 0)
            ) return candidate
        }
        return null
    }
}
