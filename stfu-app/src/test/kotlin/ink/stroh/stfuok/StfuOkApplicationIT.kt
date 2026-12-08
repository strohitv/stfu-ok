package ink.stroh.stfuok

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@SpringBootTest
@Import(FakeOutboundAdapters::class)
class StfuOkApplicationIT {

	@Test
	fun contextLoads() {
	}

}
