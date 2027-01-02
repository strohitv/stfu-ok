package spike

import ink.stroh.stfuok.adapter.ui.MainController
import ink.stroh.stfuok.adapter.ui.account.AccountModel
import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.archive.ArchiveController
import ink.stroh.stfuok.adapter.ui.archive.fakeArchiveController
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.paths.PathsController
import ink.stroh.stfuok.adapter.ui.paths.fakePathsController
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.queue.QueueController
import ink.stroh.stfuok.adapter.ui.queue.QueueListModel
import ink.stroh.stfuok.adapter.ui.queue.UploadItemPresenter
import ink.stroh.stfuok.adapter.ui.speedlimit.FakeBandwidthLimitPort
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitController
import ink.stroh.stfuok.adapter.ui.speedlimit.SpeedLimitModel
import ink.stroh.stfuok.adapter.ui.templates.TemplatesController
import ink.stroh.stfuok.testkit.MutableClock
import javafx.embed.swing.SwingFXUtils
import javafx.scene.Scene
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** SPIKE, never committed: snapshots of the views to look at the layout. */
class SnapshotSpikeTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = java.util.concurrent.Executor { it.run() }
    private val views = FxmlViews(messages) { type ->
        when (type) {
            QueueController::class.java -> QueueController(QueueListModel(FakeQueuePort(), FakeEventPort(), UploadItemPresenter(messages, MutableClock()), messages, now, now), messages)
            SpeedLimitController::class.java -> SpeedLimitController(SpeedLimitModel(FakeBandwidthLimitPort(), messages, now, now)) {}
            PathsController::class.java -> fakePathsController(messages, now)
            ArchiveController::class.java -> fakeArchiveController(messages, now)
            ink.stroh.stfuok.adapter.ui.run.RunControlController::class.java -> ink.stroh.stfuok.adapter.ui.run.fakeRunControlController(messages, now)
            TemplatesController::class.java -> TemplatesController()
            MainController::class.java -> MainController(AccountModel(FakeAccountPort(), FakeEventPort(), messages, now, now), { _, _ -> }, { _, _ -> }, {}, {})
            else -> type.getDeclaredConstructor().newInstance()
        }
    }

    @Test
    fun snapshots() {
        val out = File(System.getProperty("snap.dir", "/tmp"))
        val names = java.nio.file.Path.of("src/main/resources/ui").toFile().list()!!.filter { it.endsWith(".fxml") }.map { it.removeSuffix(".fxml") }
            .filter { it !in setOf("queue", "paths", "archive", "run-control", "speed-limit") }
        names.map { it to if (it == "main" || it == "templates") (1100.0 to 760.0) else (0.0 to 0.0) }.forEach { (name, size) ->
            FxThread.run {
                val root = views.load(name)
                val scene = if (size.first > 0) Scene(root, size.first, size.second) else Scene(root)
                root.applyCss(); root.layout()
                ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png", File(out, "$name.png"))
            }
        }
    }
}
