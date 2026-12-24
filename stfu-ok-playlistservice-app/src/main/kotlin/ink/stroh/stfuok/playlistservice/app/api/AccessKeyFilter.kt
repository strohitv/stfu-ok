package ink.stroh.stfuok.playlistservice.app.api

import ink.stroh.stfuok.playlistservice.api.Api
import ink.stroh.stfuok.playlistservice.app.access.AccessKey
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * PS5 P7, DEC Q278: every /api/v1 call except GET /api/v1/version needs "Authorization: Bearer <access key>";
 * otherwise 401 ACCESS_DENIED. The header is never logged.
 */
@Component
class AccessKeyFilter(private val accessKey: AccessKey) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        request.method == "GET" && request.requestURI == "${Api.BASE}/version"

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val presented = request.getHeader(HttpHeaders.AUTHORIZATION)?.takeIf { it.startsWith(BEARER) }?.removePrefix(BEARER)
        if (accessKey.matches(presented)) {
            chain.doFilter(request, response)
            return
        }
        response.status = HttpServletResponse.SC_UNAUTHORIZED
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.writer.write("""{"code":"ACCESS_DENIED","category":"ACCESS_DENIED","detail":"The access key is missing or wrong"}""")
    }

    private companion object {
        const val BEARER = "Bearer "
    }
}
