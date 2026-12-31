package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.testkit.TaskbarProgressContract

/** The fallback where no taskbar can show progress (spec/08, DEC G5). */
class NoOpTaskbarProgressTest : TaskbarProgressContract() {
    override val port = NoOpTaskbarProgress

    override fun breakTheFeature() = Unit
}
