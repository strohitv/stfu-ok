package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.queue.FakeEventPort
import ink.stroh.stfuok.adapter.ui.starttimes.StartChoices
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.domain.StartOptions
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.ButtonBase
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The run controls of the queue tab (old W1, DEC Q205-Q214, U1-U6). */
class RunControlControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort()
    private val runs = RecordingRunControl()
    private val events = FakeEventPort()
    private val queue = ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort()
    private val model = RunControlModel(accounts, runs, queue, events, messages, ZoneId.of("Europe/Berlin"), now, now)
    private val opened = mutableListOf<String>()
    private var startChoices: StartChoices? = StartChoices(emptySet(), emptyMap(), StartOptions())
    private var programChoice = setOf(7L)
    private var confirmAnswer = false
    private val shownErrors = mutableListOf<String>()
    private val views = FxmlViews(messages) {
        RunControlController(
            model,
            startTimes = { _, chosen -> opened += "startTimes"; startChoices?.let(chosen) },
            processes = { _, current, chosen -> opened += "processes $current"; chosen(programChoice) },
            showError = { shownErrors += it },
            addVideos = { opened += "addVideos" },
            confirm = { title, text -> opened += "confirm $title | $text"; confirmAnswer },
        )
    }

    private fun connect() {
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }

    private fun Parent.node(id: String): Node = lookup("#$id")
    @Suppress("UNCHECKED_CAST")
    private fun Parent.endActionBox() = node("endActionBox") as ComboBox<EndAction>

    private fun Parent.text(id: String) = (node(id) as? Label)?.text ?: (node(id) as ButtonBase).text

    /** The entries as main.fxml has them; the fixed texts come from there. */
    private fun uploadsMenu() = UploadsMenu(
        javafx.scene.control.MenuItem("Videos hinzufügen..."), javafx.scene.control.MenuItem("Warteschlange leeren..."), javafx.scene.control.MenuItem(),
        javafx.scene.control.MenuItem("Nach dem aktuellen Upload beenden"), javafx.scene.control.MenuItem(),
        javafx.scene.control.MenuItem("AutoUploader mit Startzeiten..."), javafx.scene.control.MenuItem(),
        javafx.scene.control.MenuItem("Programme wählen..."), javafx.scene.control.MenuItem("Herunterfahren abbrechen"),
        javafx.scene.control.Menu("Am Ende"), javafx.scene.control.CheckMenuItem("Programmenden abwarten"),
    )

    /** KB2 test 10, P2, P3: a start/stop entry says what it does now and is enabled like its buttons; "Alles" like its button. */
    @Test
    fun theMenuEntriesFollowTheRunState() {
        connect()

        val shown = FxThread.run {
            val (_, controller) = views.loadWithController<RunControlController>("run-control")
            val menu = uploadsMenu().also(controller::attach)
            fun entries() = listOf(menu.queue, menu.finish, menu.autoUploader, menu.startTimes, menu.all).joinToString { "${it.text}=${!it.isDisable}" }
            val stopped = entries()
            running(ink.stroh.stfuok.core.domain.RunState.QUEUE_ONLY)
            val queue = entries()
            running(ink.stroh.stfuok.core.domain.RunState.AUTO_UPLOADER)
            listOf(stopped, queue, entries())
        }

        assertEquals(
            listOf(
                "Warteschlange starten=true, Nach dem aktuellen Upload beenden=false, AutoUploader starten=true, AutoUploader mit Startzeiten...=true, Alles starten=true",
                "Warteschlange stoppen=true, Nach dem aktuellen Upload beenden=true, AutoUploader starten=true, AutoUploader mit Startzeiten...=true, Alles starten=true",
                "Warteschlange stoppen=true, Nach dem aktuellen Upload beenden=true, AutoUploader stoppen=true, AutoUploader mit Startzeiten...=false, Alles stoppen=true",
            ),
            shown,
        )
    }

    /** KB2 test 11, P2: one entry (Strg+U, Strg+G) starts what is stopped and stops what runs; Strg+F finishes. */
    @Test
    fun theStartStopEntriesToggle() {
        connect()

        FxThread.run {
            val (_, controller) = views.loadWithController<RunControlController>("run-control")
            val menu = uploadsMenu().also(controller::attach)
            menu.queue.fire()
            menu.autoUploader.fire()
            running(ink.stroh.stfuok.core.domain.RunState.AUTO_UPLOADER)
            menu.finish.fire()
            menu.queue.fire()
            menu.autoUploader.fire()
        }

        assertEquals(
            listOf("startQueue NOTHING []", "startAutoUploader NOTHING [] queue=false ignored=[] options=[]", "finishThenStop", "stopQueue", "stopAutoUploader"),
            runs.calls,
        )
    }

    /** KB2 test 12, P4: "Videos hinzufügen..." opens the dialog; "Warteschlange leeren..." asks the button's question first. */
    @Test
    fun theAddAndClearEntriesDoWhatTheirButtonsDo() {
        connect()

        FxThread.run {
            val (_, controller) = views.loadWithController<RunControlController>("run-control")
            val menu = uploadsMenu().also(controller::attach)
            menu.addVideos.fire()
            menu.clearQueue.fire()
            confirmAnswer = true
            menu.clearQueue.fire()
        }

        assertEquals(
            listOf("addVideos") + List(2) {
                "confirm Warteschlange wirklich leeren? | Hiermit wird die Warteschlange vollständig geleert, alle laufenden Uploads " +
                    "werden abgebrochen.\n\nMöchtest du das wirklich tun?"
            },
            opened,
        )
        assertEquals(listOf("clear UC1"), queue.calls.filter { it.startsWith("clear") })
    }

    /** KB2 test 13: "AutoUploader mit Startzeiten..." does what "Erweitert..." does. */
    @Test
    fun theStartTimesEntryStartsWithTheChosenTimes() {
        connect()

        FxThread.run {
            val (_, controller) = views.loadWithController<RunControlController>("run-control")
            uploadsMenu().also(controller::attach).startTimes.fire()
        }

        assertEquals(listOf("startTimes"), opened)
        assertEquals(listOf("startAutoUploader NOTHING [] queue=false ignored=[] options=[]"), runs.calls)
    }

    /** KB2 test 14: "Am Ende" has the five end actions as radio entries, kept equal to the box both ways. */
    @Test
    fun theEndActionEntriesFollowTheBox() {
        val shown = FxThread.run {
            val (root, controller) = views.loadWithController<RunControlController>("run-control")
            val menu = uploadsMenu().also(controller::attach)
            val entries = menu.endAction.items.map { it as javafx.scene.control.RadioMenuItem }
            fun chosen() = entries.filter { it.isSelected }.map { it.text }
            val first = chosen()
            root.endActionBox().value = EndAction.SHUT_DOWN
            val fromBox = chosen()
            entries.single { it.text == "Skript ausführen" }.fire()
            listOf(entries.map { it.text }, first, fromBox, chosen(), listOf(root.endActionBox().value.name))
        }

        assertEquals(
            listOf(
                listOf("Nichts tun", "Programm schließen", "Herunterfahren", "Befehl ausführen", "Skript ausführen"),
                listOf("Nichts tun"), listOf("Herunterfahren"), listOf("Skript ausführen"), listOf("RUN_SCRIPT"),
            ),
            shown,
        )
    }

    /** KB2 test 15: "Programmenden abwarten" follows its check box, ticking it opens "Prozesse wählen"; "Programme wählen..." needs it. */
    @Test
    fun theWaitForProgramsEntryFollowsTheCheckBox() {
        connect()

        val states = FxThread.run {
            val (root, controller) = views.loadWithController<RunControlController>("run-control")
            val menu = uploadsMenu().also(controller::attach)
            val box = root.node("waitForProgramsBox") as CheckBox
            fun state() = listOf(menu.waitForPrograms.isSelected, menu.waitForPrograms.isDisable, menu.programs.isDisable)
            val before = state()
            root.endActionBox().value = EndAction.SHUT_DOWN
            val withEnd = state()
            // A click ticks a check entry, then fires it (JavaFX's menu does both).
            menu.waitForPrograms.isSelected = true
            menu.waitForPrograms.fire()
            val ticked = state() + box.isSelected
            menu.programs.fire()
            listOf(before, withEnd, ticked)
        }

        assertEquals(listOf(listOf(false, true, true), listOf(false, false, true), listOf(true, false, false, true)), states)
        assertEquals(listOf("processes []", "processes [7]"), opened)
    }

    /** KB2 test 24, P11 (owner review): one row of AutoUploader, Warteschlange, "Alles" and the group "Am Ende"; the shutdown row below. */
    @Test
    fun theEndActionIsAGroupOfItsOwnBesideTheOthers() {
        connect()

        val layout = FxThread.run {
            val root = views.load("run-control") as Parent
            val row = root.childrenUnmodifiable.first() as Parent
            fun leaves(node: Node): List<Node> = if (node is Parent && node !is javafx.scene.control.Control) node.childrenUnmodifiable.flatMap(::leaves) else listOf(node)
            fun describe(node: Node) = node.id ?: (node as? Label)?.text ?: (node as? ButtonBase)?.text ?: node.javaClass.simpleName
            val parts = row.childrenUnmodifiable.filterNot { it is javafx.scene.control.Separator }
            listOf(
                parts.map { part -> describe(leaves(part).first()) },
                leaves(parts.last()).map(::describe),
                root.childrenUnmodifiable.map { it.id ?: it.javaClass.simpleName },
            )
        }

        assertEquals(
            listOf(
                listOf("Automatischer Videoupload", "Warteschlange", "allButton", "Am Ende"),
                listOf("Am Ende", "endActionBox", "waitForProgramsBox", "programsButton"),
                listOf("HBox", "shutdownRow"),
            ),
            layout,
        )
    }

    /** DEC U4, U5: the state texts, the button texts and which are enabled when nothing runs. */
    @Test
    fun whenNothingRunsTheStartsAreEnabled() {
        connect()

        val shown = FxThread.run {
            val root = views.load("run-control")
            val ids = listOf("startAutoUploaderButton", "advancedButton", "stopAutoUploaderButton", "startQueueButton", "stopQueueButton", "allButton")
            listOf(
                root.text("autoUploaderText"), root.text("queueText"),
                ids.joinToString { "${root.text(it)}=${!root.node(it).isDisable}" },
                root.endActionBox().let { box -> box.items.map { box.converter.toString(it) } },
                (root.node("waitForProgramsBox") as CheckBox).isDisable, root.node("shutdownRow").isVisible,
            )
        }

        assertEquals(
            listOf(
                "Der AutoUploader ist gestoppt", "Die Warteschlange ist gestoppt",
                "AutoUploader starten=true, Erweitert...=true, AutoUploader stoppen=false, Warteschlange starten=true, " +
                    "Warteschlange stoppen=false, Alles starten=true",
                listOf("Nichts tun", "Programm schließen", "Herunterfahren", "Befehl ausführen", "Skript ausführen"), true, false,
            ),
            shown,
        )
    }

    private fun Parent.press(id: String) = (node(id) as ButtonBase).fire()

    private fun running(state: ink.stroh.stfuok.core.domain.RunState) {
        runs.status = ink.stroh.stfuok.core.domain.RunStatus(state)
        events.publish(ink.stroh.stfuok.core.port.inbound.Event(ink.stroh.stfuok.core.port.inbound.EventType.RUN_STATE_CHANGED, "run", null, 1, java.time.Instant.EPOCH, emptyMap()))
    }

    /** DEC Q257: start and stop are never shown together; a running AutoUploader hides "Starten" and "Erweitert...". */
    @Test
    fun startAndStopAreShownOneAtATime() {
        connect()
        val ids = listOf("startAutoUploaderButton", "advancedButton", "stopAutoUploaderButton", "startQueueButton", "stopQueueButton")

        val shown = FxThread.run {
            val root = views.load("run-control")
            fun visible() = ids.filter { root.node(it).isVisible && root.node(it).isManaged }
            val stopped = visible()
            running(ink.stroh.stfuok.core.domain.RunState.AUTO_UPLOADER)
            val both = visible()
            running(ink.stroh.stfuok.core.domain.RunState.WATCHING)
            listOf(stopped, both, visible())
        }

        assertEquals(
            listOf(
                listOf("startAutoUploaderButton", "advancedButton", "startQueueButton"),
                listOf("stopAutoUploaderButton", "stopQueueButton"),
                listOf("stopAutoUploaderButton", "startQueueButton"),
            ),
            shown,
        )
    }

    /** DEC U3-U5: each button calls its command; "Erweitert..." starts with the dialog's choices, none when cancelled. */
    @Test
    fun theButtonsRunTheirCommands() {
        connect()

        FxThread.run {
            val root = views.load("run-control")
            listOf("startAutoUploaderButton", "advancedButton", "startQueueButton", "allButton").forEach { root.press(it) }
            startChoices = null
            root.press("advancedButton")
            running(ink.stroh.stfuok.core.domain.RunState.AUTO_UPLOADER)
            listOf("stopAutoUploaderButton", "stopQueueButton", "allButton").forEach { root.press(it) }
            (root.node("stopQueueButton") as javafx.scene.control.SplitMenuButton).items.single().fire()
        }

        assertEquals(
            listOf(
                "startAutoUploader NOTHING [] queue=false ignored=[] options=[]",
                "startAutoUploader NOTHING [] queue=false ignored=[] options=[]",
                "startQueue NOTHING []",
                "startAutoUploader NOTHING [] queue=true ignored=[] options=[]",
                "stopAutoUploader", "stopQueue", "stop", "finishThenStop",
            ),
            runs.calls,
        )
        assertEquals(listOf("startTimes", "startTimes"), opened)
    }

    /** Old W1/W10 (DEC Q212): ticking opens "Prozesse wählen"; "..." only while ticked; none chosen unticks. */
    @Test
    fun ticking_WaitForPrograms_OpensTheDialog() {
        connect()

        val states = FxThread.run {
            val root = views.load("run-control")
            val box = root.node("waitForProgramsBox") as CheckBox
            val dots = root.node("programsButton")
            val before = dots.isDisable
            root.endActionBox().value = EndAction.SHUT_DOWN
            box.fire()
            val ticked = listOf(box.isSelected, dots.isDisable, model.programs)
            programChoice = emptySet()
            root.press("programsButton")
            listOf(before) + ticked + listOf(box.isSelected, dots.isDisable, model.programs)
        }

        assertEquals(listOf(true, true, false, setOf(7L), false, true, emptySet<Long>()), states)
        assertEquals(listOf("processes []", "processes [7]"), opened)
    }

    /** DEC Q209, Q211: the shutdown row shows while a shutdown waits and cancels it; refusals reach the message box. */
    @Test
    fun aWaitingShutdownAndRefusalsAreShown() {
        connect()

        val shown = FxThread.run {
            val root = views.load("run-control")
            runs.status = ink.stroh.stfuok.core.domain.RunStatus(
                ink.stroh.stfuok.core.domain.RunState.STOPPED, EndAction.SHUT_DOWN, java.time.Instant.parse("2026-03-01T17:05:30Z"),
            )
            events.publish(ink.stroh.stfuok.core.port.inbound.Event(ink.stroh.stfuok.core.port.inbound.EventType.END_ACTION_PENDING, "run", null, 1, java.time.Instant.EPOCH, emptyMap()))
            val row = root.node("shutdownRow").isVisible to root.text("shutdownText")
            root.press("cancelShutdownButton")
            runs.refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.NO_ACTIVE_DIRECTORY)
            root.press("startAutoUploaderButton")
            row
        }

        assertEquals(true to "Der Computer wird um 18:05:30 heruntergefahren.", shown)
        assertEquals("cancelEndAction", runs.calls.first())
        assertEquals(listOf(messages.text("error.noActiveDirectory")), shownErrors)
    }

    /** The controls follow the events only while they are in a scene. */
    @Test
    fun leavingTheSceneStopsFollowingTheEvents() {
        val closed = FxThread.run {
            val scene = javafx.scene.Scene(views.load("run-control"))
            scene.root = javafx.scene.layout.Pane()
            events.closed
        }

        assertEquals(1, closed)
    }

    /** DEC Q217, W1: "+" in the queue group opens the add-videos dialog, only with a channel. */
    @Test
    fun plusOpensTheAddVideosDialogWithAChannel() {
        val states = FxThread.run {
            val root = views.load("run-control")
            val without = root.node("addVideosButton").isDisable
            connect()
            events.publish(ink.stroh.stfuok.core.port.inbound.Event(ink.stroh.stfuok.core.port.inbound.EventType.ACCOUNT_SIGNED_IN, "a", null, 1, java.time.Instant.EPOCH, emptyMap()))
            root.press("addVideosButton")
            listOf(without, root.node("addVideosButton").isDisable)
        }

        assertEquals(listOf(true, false), states)
        assertEquals(listOf("addVideos"), opened)
    }

    /** Old W1, DEC Q216, W2: "x" asks the old question; only "Ja" clears the queue; only with a channel. */
    @Test
    fun xClearsTheQueueAfterTheQuestion() {
        connect()

        val disabled = FxThread.run {
            val root = views.load("run-control")
            root.press("clearQueueButton")
            confirmAnswer = true
            root.press("clearQueueButton")
            root.node("clearQueueButton").isDisable
        }

        assertEquals(false, disabled)
        assertEquals(
            List(2) {
                "confirm Warteschlange wirklich leeren? | Hiermit wird die Warteschlange vollständig geleert, alle laufenden Uploads " +
                    "werden abgebrochen.\n\nMöchtest du das wirklich tun?"
            },
            opened,
        )
        assertEquals(listOf("clear UC1"), queue.calls.filter { it.startsWith("clear") })
    }
}
