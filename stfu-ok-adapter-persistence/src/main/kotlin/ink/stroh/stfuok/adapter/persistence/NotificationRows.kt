package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import org.springframework.jdbc.core.simple.JdbcClient

/** Notification settings as one row per event with its desktop and mail flags; the receiver is on the owner's row. */
internal class NotificationRows(private val jdbc: JdbcClient, private val table: String, private val ownerColumn: String) {

    fun insert(ownerId: Long, settings: NotificationSettings) {
        (settings.desktop + settings.mail).forEach { event ->
            jdbc.sql("INSERT INTO $table ($ownerColumn, event, desktop, mail) VALUES (?, ?, ?, ?)")
                .params(ownerId, event.name, event in settings.desktop, event in settings.mail)
                .update()
        }
    }

    fun delete(ownerId: Long) {
        jdbc.sql("DELETE FROM $table WHERE $ownerColumn = ?").param(ownerId).update()
    }

    fun read(ownerId: Long, mailReceiver: String): NotificationSettings {
        val rows = jdbc.sql("SELECT event, desktop, mail FROM $table WHERE $ownerColumn = ?")
            .param(ownerId)
            .query { rs, _ -> Triple(enumOf<NotificationEvent>(rs.getString("event")), rs.getBoolean("desktop"), rs.getBoolean("mail")) }
            .list()
        return NotificationSettings(
            desktop = rows.filter { it.second }.map { it.first }.toSet(),
            mail = rows.filter { it.third }.map { it.first }.toSet(),
            mailReceiver = mailReceiver,
        )
    }
}
