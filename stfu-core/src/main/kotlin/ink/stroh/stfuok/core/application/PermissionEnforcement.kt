package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.RequiresPermission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.lang.reflect.Proxy

object PermissionEnforcement {

    fun <T : Any> protect(port: Class<T>, target: T): T =
        port.cast(
            Proxy.newProxyInstance(port.classLoader, arrayOf(port)) { _, method, _ ->
                val required = method.getAnnotation(RequiresPermission::class.java).value
                UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf(required.name)))
            },
        )
}
