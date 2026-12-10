package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.http.HttpRequest
import com.google.api.client.http.HttpRequestInitializer
import java.time.Duration

/** Explicit timeouts of every call to Google (spec/05 "Network", DEC Q99); E4 tunes uploads. */
data class GoogleTimeouts(val connect: Duration, val read: Duration) : HttpRequestInitializer {
    override fun initialize(request: HttpRequest) {
        request.connectTimeout = connect.toMillis().toInt()
        request.readTimeout = read.toMillis().toInt()
    }
}
