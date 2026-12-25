package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executor

/**
 * PS7a P1: what the host (stfu-ok, PS7b; the control program, PS7c) hands the window. [worker] runs client calls
 * (the window keeps them in order, P6), [fx] is the JavaFX thread, [waiter] waits for the sign-in's redirect,
 * [browser] opens an address and answers whether it could, [ticker] repeats the tasks' refresh.
 */
class WindowContext(
    val client: PlaylistServiceClient,
    val address: String,
    val locale: Locale,
    val worker: Executor,
    val fx: Executor,
    val waiter: Executor,
    val zone: ZoneId,
    val browser: (String) -> Boolean,
    val ticker: Ticker,
    val onAccessKeyRenewed: (String) -> Unit,
    val openSettings: (() -> Unit)? = null,
)
