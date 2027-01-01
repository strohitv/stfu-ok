package ink.stroh.stfuok.architecture.fixture.adapter.youtube

import ink.stroh.stfuok.architecture.fakelib.youtube.FakeVideo

/** Fixture: the YouTube adapter maps library types to its own types. */
class YouTubeUploadAdapter {
    fun titleOf(video: FakeVideo): String = video.title
}
