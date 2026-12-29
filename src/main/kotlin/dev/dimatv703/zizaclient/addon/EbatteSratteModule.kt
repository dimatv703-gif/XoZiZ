package dev.dimatv703.zizaclient.addon

import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.Player
import net.minecraft.world.InteractionResult
import su.zizaclient.api.addon.feature.AddonModule
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeText

object EbatteSratteModule : AddonModule("ebatte-sratte", "misc", listOf("ebatte", "hitmessage")) {
    private var delaySeconds by setting("Delay", 5, 1..30)
    private var serverMode by setting("Server", ChatMode.FUNNY_GAME)

    @Volatile
    private var moduleActive = false

    private var lastMessageAt = 0L

    private val messageFile: Path
        get() = FabricLoader.getInstance().gameDir
            .resolve("zizaClientAddons")
            .resolve("ebattesratte.txt")

    init {
        // Send on the player's attack click; damage confirmation is deliberately not required.
        AttackEntityCallback.EVENT.register { player, world, hand, entity, hitResult ->
            val mc = Minecraft.getInstance()
            val localPlayer = mc.player
            if (moduleActive && player === localPlayer && entity is Player && localPlayer != null) {
                val now = System.currentTimeMillis()
                if (now - lastMessageAt >= delaySeconds * 1000L) {
                    val line = loadMessages().randomOrNull()
                    if (line != null) {
                        val message = "${entity.name.string} $line".trim().take(200)
                        if (message.isNotEmpty()) {
                            when (serverMode) {
                                ChatMode.FUNNY_GAME -> localPlayer.connection.sendChat("!$message")
                                ChatMode.LOCAL -> localPlayer.connection.sendChat(message)
                            }
                            lastMessageAt = now
                        }
                    }
                }
            }
            InteractionResult.PASS
        }
    }

    override fun onEnable() {
        moduleActive = true
    }

    override fun onDisable() {
        moduleActive = false
        lastMessageAt = 0L
    }

    private fun loadMessages(): List<String> {
        return try {
            Files.createDirectories(messageFile.parent)
            if (!messageFile.exists()) {
                messageFile.writeText(
                    "# Одна строка = один вариант сообщения. Ник атакованного игрока автоматически добавляется в начало.\\n" +
                    "хорошая игра!\\n" +
                    "GG!\\n"
                )
            }
            messageFile.readLines()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("#") }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private enum class ChatMode {
        FUNNY_GAME,
        LOCAL
    }
}
