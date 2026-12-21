package ink.stroh.stfuok.playlistservice.adapter.persistence

/** The service's Flyway migrations, one folder per vendor (DEC Q290), apart from stfu-ok's db/migration. */
object ServiceMigrations {
    fun location(vendor: ServiceDatabaseVendor): String = "classpath:db/playlistservice/${vendor.name.lowercase()}"
}
