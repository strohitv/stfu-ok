package ink.stroh.stfuok

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals

@SpringBootTest
@Import(FakeOutboundAdapters::class)
class StfuOkApplicationIT {

	@Autowired
	lateinit var context: ApplicationContext

	@Test
	fun contextLoads() {
	}

	/** PS3 P1: the playlist service is its own program; stfu-ok's scan of ink.stroh.stfuok never starts its parts. */
	@Test
	fun noPartOfThePlaylistServiceIsStarted() {
		assertEquals(
			emptyList(),
			context.beanDefinitionNames.filter { context.getType(it)?.packageName?.startsWith("ink.stroh.stfuok.playlistservice") == true },
		)
	}

}
