package ink.stroh.stfuok.architecture.fixture.ui

/** Fixture: a window built with Swing (AC2c P7: every window is a JavaFX Stage). */
class SwingMainWindow(val frame: javax.swing.JFrame)

/** Fixture: a window built with JavaFX only. */
class StageMainWindow(val stage: javafx.stage.Stage)
