package ink.stroh.stfuok.architecture.fixture.core.port.outbound

import ink.stroh.stfuok.architecture.fakelib.youtube.FakeVideo

/** Fixture: an outbound port that exposes a YouTube library type. */
interface VideoUploadPort {
    fun upload(video: FakeVideo)
}
