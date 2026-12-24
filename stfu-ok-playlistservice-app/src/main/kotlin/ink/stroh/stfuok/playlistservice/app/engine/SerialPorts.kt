package ink.stroh.stfuok.playlistservice.app.engine

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.TaskEdit
import ink.stroh.stfuok.playlistservice.core.domain.TaskFilter
import ink.stroh.stfuok.playlistservice.core.domain.TaskId
import ink.stroh.stfuok.playlistservice.core.domain.TaskInput
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.TaskPort

/** PS5 P10: the task use cases, each call on the service thread. */
class SerialTaskPort(private val port: TaskPort, private val thread: ServiceThread) : TaskPort {
    override fun create(input: TaskInput) = thread.call { port.create(input) }
    override fun edit(id: TaskId, version: Long, edit: TaskEdit) = thread.call { port.edit(id, version, edit) }
    override fun retry(id: TaskId, version: Long) = thread.call { port.retry(id, version) }
    override fun delete(id: TaskId, version: Long) = thread.call { port.delete(id, version) }
    override fun deleteAll(channel: ChannelId) = thread.call { port.deleteAll(channel) }
    override fun list(filter: TaskFilter) = thread.call { port.list(filter) }
}

/** PS5 P10: the channel use cases, each call on the service thread. */
class SerialChannelPort(private val port: ChannelPort, private val thread: ServiceThread) : ChannelPort {
    override fun link(request: LinkRequest) = thread.call { port.link(request) }
    override fun channels() = thread.call { port.channels() }
    override fun playlists(channel: ChannelId) = thread.call { port.playlists(channel) }
    override fun unlink(channel: ChannelId) = thread.call { port.unlink(channel) }
}
