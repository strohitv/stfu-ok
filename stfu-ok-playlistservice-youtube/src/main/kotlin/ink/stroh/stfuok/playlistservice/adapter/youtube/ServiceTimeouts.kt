package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.http.HttpRequest
import com.google.api.client.http.HttpRequestInitializer
import java.time.Duration

/** Explicit timeouts of every call to Google, as in stfu-ok (PS4 P8, spec/05 "Network"). */
data class ServiceTimeouts(
    val connect: Duration = Duration.ofSeconds(20),
    val read: Duration = Duration.ofSeconds(60),
) : HttpRequestInitializer {
    override fun initialize(request: HttpRequest) {
        request.connectTimeout = connect.toMillis().toInt()
        request.readTimeout = read.toMillis().toInt()
    }
}
