package ink.stroh.stfuok.startup

import ink.stroh.stfuok.instance.SingleInstance

import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** A second process for SingleInstanceIT: holds the instance of the folder in args[0] until it is told "show". */
object InstanceProbe {
    @JvmStatic
    fun main(args: Array<String>) {
        val shown = CountDownLatch(1)
        val held = SingleInstance(Path.of(args[0])).claim { shown.countDown() }
        println(if (held == null) "busy" else "holding")
        System.out.flush()
        val ok = shown.await(30, TimeUnit.SECONDS)
        println(if (ok) "shown" else "timeout")
        System.out.flush()
        held?.close()
    }
}
