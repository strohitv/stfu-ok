package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.testkit.TaskbarProgressContract
import java.util.concurrent.Executors

/** The app's taskbar progress when nothing can be shown (DEC G5): the contract on the no-op path. */
class SystemTaskbarProgressTest : TaskbarProgressContract() {
    override val port = SystemTaskbarProgress(TaskbarChoice.None("headless JVM"), "stfu-ok.desktop", Executors.newSingleThreadExecutor())

    override fun breakTheFeature() = port.close()
}
