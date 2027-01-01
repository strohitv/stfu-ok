package ink.stroh.stfuok.architecture.fixture.core.port.inbound

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.RequiresPermission
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** Fixture: an inbound port whose methods declare their permission and take the caller context. FixturePort does neither. */
interface TaggedFixturePort {
    @RequiresPermission(Permission.READ)
    fun find(caller: CallerContext, title: String): UseCaseResult<FixtureView>
}

/** Fixture: tagged, but without the caller context. */
interface CallerlessFixturePort {
    @RequiresPermission(Permission.READ)
    fun find(title: String): UseCaseResult<FixtureView>
}
