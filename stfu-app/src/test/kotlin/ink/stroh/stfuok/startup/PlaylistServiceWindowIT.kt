package ink.stroh.stfuok.startup

import ink.stroh.stfuok.FakeOutboundAdapters
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlistservice.PlaylistServiceWindows
import javafx.application.Platform
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Labeled
import javafx.stage.Stage
import javafx.stage.Window
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals

/** PS7b item 46: the started app opens "Playlistservice..." and, with no service set up, says so. */
@SpringBootTest
@Import(FakeOutboundAdapters::class)
class PlaylistServiceWindowIT {
    @Autowired
    lateinit var windows: PlaylistServiceWindows

    @Autowired
    lateinit var messages: UiMessages

    private fun <T> onFx(block: () -> T): T {
        runCatching { Platform.startup {} }
        Platform.setImplicitExit(false)
        val result = CompletableFuture<T>()
        Platform.runLater { runCatching(block).fold(result::complete, result::completeExceptionally) }
        return result.get(10, TimeUnit.SECONDS)
    }

    private fun texts(node: Node): List<String> = listOfNotNull((node as? Labeled)?.text?.takeIf { it.isNotEmpty() }) +
        ((node as? Parent)?.childrenUnmodifiable?.flatMap(::texts) ?: emptyList())

    private fun shownStage(): Stage? = Window.getWindows().filterIsInstance<Stage>().firstOrNull { it.isShowing }

    @Test
    fun theMenuEntryOpensTheWindowThatSaysTheServiceIsNotSetUp() {
        onFx { windows.open(null) }

        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        var shown: List<String>? = null
        while (shown == null && System.nanoTime() < deadline) {
            shown = onFx { shownStage()?.let { listOf(it.title) + texts(it.scene.root) } }
        }

        assertEquals(
            listOf("playlistService.window.title", "playlistService.notSetUp", "playlistService.openSettings").map { messages.text(it) },
            shown,
        )
        onFx { shownStage()?.close() }
    }
}
