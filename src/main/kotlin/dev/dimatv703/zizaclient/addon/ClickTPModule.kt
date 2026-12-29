package dev.dimatv703.zizaclient.addon

import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.world.phys.BlockHitResult
import su.zizaclient.api.addon.feature.AddonModule
import su.zizaclient.api.event.events.player.PlayerUpdateEvent
import su.zizaclient.gofra.Flow

object ClickTPModule : AddonModule("click-tp", "misc", listOf("ctp", "clicktp")) {
    private var blockOffset by setting("BlockOffset", 1.0f, -1.0f..1.0f)
    private var spoofs by setting("Spoofs", 0, 0..40)
    private var ground by setting("Ground", false)
    private var range by setting("Range", 256.0f, 1.0f..256.0f)

    private var cooldown = 0

    override fun onDisable() {
        cooldown = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        if (cooldown > 0) cooldown--

        val minecraft = Minecraft.getInstance()
        val player = minecraft.player ?: return
        if (minecraft.level == null || !minecraft.options.keyPickItem.isDown || cooldown > 0) return

        val hit = player.pick(range.toDouble(), 1.0f, false)
        if (hit !is BlockHitResult) return

        val block = hit.blockPos
        if (minecraft.level!!.getBlockState(block).isAir) return

        val x = block.x + 0.5
        val y = block.y + 0.5 + blockOffset
        val z = block.z + 0.5

        repeat(spoofs) {
            player.connection.send(ServerboundMovePlayerPacket.Pos(x, y, z, ground, false))
        }

        player.setPos(x, y, z)
        cooldown = 5
    }
}
