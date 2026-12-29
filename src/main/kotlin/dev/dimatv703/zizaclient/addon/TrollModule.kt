package dev.dimatv703.zizaclient.addon

import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import su.zizaclient.api.addon.feature.AddonModule
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeText

object TrollModule : AddonModule("troll", "misc", listOf("trollmessage")) {
    private var delaySeconds by setting("Delay", 5, 1..30)
    private var serverMode by setting("Server", ChatMode.FUNNY_GAME)

    @Volatile
    private var runId = 0L
    @Volatile
    private var runningPlayerId: java.util.UUID? = null
    @Volatile
    private var runningTarget: String? = null

    private val messageFile: Path
        get() = FabricLoader.getInstance().gameDir
            .resolve("zizaClientAddons")
            .resolve("ebattesratte.txt")

    init {
        ClientSendMessageEvents.ALLOW_CHAT.register { message ->
            when {
                message.trim().equals(".stop", ignoreCase = true) -> {
                    stopTrolling()
                    false
                }
                message.trim().equals(".troll", ignoreCase = true) ||
                    message.trim().startsWith(".troll ", ignoreCase = true) -> {
                    handleCommand(message)
                    false
                }
                else -> true
            }
        }
    }

    private fun handleCommand(input: String) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null || player.connection == null) return

        val parts = input.trim().split(Regex("\\s+"), limit = 2)
        if (parts.size != 2 || !parts[0].equals(".troll", ignoreCase = true)) {
            player.sendSystemMessage(Component.literal("Использование: .troll <ник>"))
            return
        }

        val targetName = parts[1].trim()
        if (!targetName.matches(Regex("[A-Za-z0-9_]{1,16}"))) {
            player.sendSystemMessage(Component.literal("Некорректный ник игрока."))
            return
        }

        if (loadMessages().isEmpty()) {
            player.sendSystemMessage(Component.literal("Файл ebattesratte.txt пуст или недоступен."))
            return
        }

        // Starting another target replaces the currently running troll loop.
        val id = ++runId
        val playerId = player.uuid
        runningPlayerId = playerId
        runningTarget = targetName
        val interval = delaySeconds
        val selectedMode = serverMode

        player.sendSystemMessage(
            Component.literal("Троллинг $targetName запущен. Интервал: $interval сек. Остановка: .stop")
        )
        scheduleMessage(id, playerId, targetName, interval, selectedMode)
    }

    private fun stopTrolling() {
        val mc = Minecraft.getInstance()
        val player = mc.player
        ++runId
        val target = runningTarget
        runningTarget = null
        runningPlayerId = null
        player?.sendSystemMessage(
            Component.literal(if (target != null) "Троллинг $target остановлен." else "Троллинг не запущен.")
        )
    }

    private fun scheduleMessage(
        id: Long,
        playerId: java.util.UUID,
        targetName: String,
        interval: Int,
        selectedMode: ChatMode
    ) {
        CompletableFuture.delayedExecutor(interval.toLong(), TimeUnit.SECONDS).execute {
            Minecraft.getInstance().execute {
                val mc = Minecraft.getInstance()
                val player = mc.player
                if (id != runId || player == null || player.uuid != playerId || mc.level == null) {
                    if (id == runId) {
                        ++runId
                        runningTarget = null
                        runningPlayerId = null
                    }
                    return@execute
                }

                val line = loadMessages().randomOrNull()
                if (line == null) {
                    ++runId
                    runningTarget = null
                    runningPlayerId = null
                    player.sendSystemMessage(Component.literal("Файл ebattesratte.txt пуст или недоступен. Троллинг остановлен."))
                    return@execute
                }

                val message = "$targetName $line".trim().take(200)
                when (selectedMode) {
                    ChatMode.FUNNY_GAME -> player.connection.sendChat("!$message")
                    ChatMode.LOCAL -> player.connection.sendChat(message)
                }

                if (id == runId) {
                    scheduleMessage(id, playerId, targetName, interval, selectedMode)
                }
            }
        }
    }

    private fun loadMessages(): List<String> {
        return try {
            Files.createDirectories(messageFile.parent)
            if (!messageFile.exists()) {
                messageFile.writeText(
                    "# Одна строка = один вариант сообщения. Ник цели автоматически добавляется в начало.\n" +
                    "хорошая игра!\n" +
                    "GG!\n"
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
