package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.RequiresPermission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

/**
 * THE one place that enforces permissions (spec/09 rule 9): wraps a use case
 * behind its inbound port, so every call checks the caller context against
 * the method's [RequiresPermission] tag before the use case runs.
 */
object PermissionEnforcement {

    fun <T : Any> protect(port: Class<T>, target: T): T {
        port.methods.filterNot { Modifier.isStatic(it.modifiers) }.forEach { method ->
            requireNotNull(method.getAnnotation(RequiresPermission::class.java)) {
                "${port.name}.${method.name} has no @RequiresPermission tag"
            }
        }
        return port.cast(
            Proxy.newProxyInstance(port.classLoader, arrayOf(port)) { _, method, arguments ->
                val args = arguments.orEmpty()
                if (method.declaringClass == Any::class.java) return@newProxyInstance method.invoke(target, *args)
                val required = method.getAnnotation(RequiresPermission::class.java).value
                val caller = args.filterIsInstance<CallerContext>().single()
                if (required in caller.permissions) {
                    try {
                        method.invoke(target, *args)
                    } catch (e: InvocationTargetException) {
                        throw e.targetException
                    }
                } else {
                    UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf(required.name)))
                }
            },
        )
    }
}
