package ink.stroh.stfuok.wiring

import ink.stroh.stfuok.core.application.AccountService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.AuthorizationPort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * The accounts (spec/05): the account service over whatever [AuthorizationPort] is wired (Google's in stfu-ok-app,
 * CS7a1 P1: the mock's in stfu-ok-mock), its port with the permission checks, and the catalogs at every start.
 */
@Configuration(proxyBeanMethods = false)
class AccountConfiguration {

    @Bean
    fun accountService(
        authorization: AuthorizationPort,
        accounts: AccountRepository,
        playlists: PlaylistPort,
        categoriesAndLanguages: CategoryLanguagePort,
        events: EventBus,
    ): AccountService = AccountService(authorization, accounts, playlists, categoriesAndLanguages, events)

    /** The port with its permission checks; the service itself is a bean only for the start (it is an AccountPort too). */
    @Bean
    @org.springframework.context.annotation.Primary
    fun accountPort(service: AccountService): AccountPort = PermissionEnforcement.protect(AccountPort::class.java, service)

    /** DEC Q255: categories and languages are loaded again at every start, in the background (they call YouTube). */
    @Bean
    fun catalogsAtStart(service: AccountService): org.springframework.context.ApplicationListener<org.springframework.boot.context.event.ApplicationReadyEvent> =
        org.springframework.context.ApplicationListener {
            Thread.ofVirtual().name("catalogs-at-start").start { service.refreshAtStart(ink.stroh.stfuok.core.port.inbound.CallerContext.LOCAL_DESKTOP) }
        }
}
