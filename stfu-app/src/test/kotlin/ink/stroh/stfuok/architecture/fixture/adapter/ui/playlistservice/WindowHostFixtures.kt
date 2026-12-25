package ink.stroh.stfuok.architecture.fixture.adapter.ui.playlistservice

import ink.stroh.stfuok.architecture.fixture.playlistservice.client.CompliantClient
import ink.stroh.stfuok.architecture.fixture.playlistservice.window.CompliantWindow

/** Fixture: the UI's window host is the other place that uses the window and the client (PS7b P11). */
class WindowHost(val window: CompliantWindow, val client: CompliantClient)
