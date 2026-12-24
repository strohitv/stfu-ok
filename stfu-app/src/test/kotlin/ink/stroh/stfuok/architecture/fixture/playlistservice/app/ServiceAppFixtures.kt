package ink.stroh.stfuok.architecture.fixture.playlistservice.app

import org.springframework.web.bind.annotation.RestController

/** Fixture: the service app may use Spring web. */
@RestController
class CompliantServiceController

/** Fixture: the service app shows a JavaFX window. */
class ServiceAppUsingJavaFx(val label: javafx.scene.control.Label)
