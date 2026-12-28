package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.PlannedVideo
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.domain.PublishTime
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The window "Templates bearbeiten" (DEC Q167-Q178, Q171): the connected channel's templates, one edited at a time.
 * Port calls run on the core executor, property changes on the JavaFX one; both run at once here and mark where.
 */
class TemplateEditModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val templates = FakeTemplatePort { where == "core" }
    private val catalog = FakeCatalog { where == "core" }
    private val playlists = ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort { where == "core" }
    private val model = TemplateEditModel(accounts, templates, catalog, playlists, messages, marking("core"), marking("fx"))
    private val legacy = ink.stroh.stfuok.adapter.ui.FakeLegacyCSharpSupportPort { where == "core" }

    /** CS6: a window with Legacy C# Support, on Windows or not. */
    private fun legacyModel(windows: Boolean) = TemplateEditModel(
        accounts, templates, catalog, playlists, messages, marking("core"), marking("fx"), legacyCSharpSupport = legacy, windows = windows,
    )
    private val channel = AccountId("UC1")
    private val opened = mutableListOf<String>()
    private val letsPlay = Template(
        TemplateId(1), channel, name = "Let's Play", title = "Teil <nummer>", description = "Beschreibung", tags = "lp, spiel",
        thumbnailPath = "/t.png", categoryId = 22, defaultLanguage = "en", privacy = Privacy.PUBLIC, license = License.CREATIVE_COMMONS,
        embeddable = false, publicStatsViewable = true, notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true,
        expertMode = true, preparationScript = "p()", cleanupScript = "c()", extraJars = "/a.jar",
    )

    init {
        model.onOpen = { opened += where }
        accounts.overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "S"), authorized = true)), null)
        templates.templates += letsPlay
        templates.templates += Template(TemplateId(2), channel, name = "Vlog")
        templates.templates += Template(TemplateId(3), channel, name = "Weg")
        templates.binned += TemplateId(3)
    }

    private fun fields() = listOf(
        model.name.get(), model.title.get(), model.description.get(), model.tags.get(), model.thumbnail.get(),
        "${model.category.get()} ${model.language.get()} ${model.privacy.get()} ${model.license.get()}",
        "${model.embeddable.get()} ${model.publicStats.get()} ${model.notifySubscribers.get()} ${model.autoLevels.get()}",
        "${model.stabilize.get()} ${model.madeForKids.get()} ${model.expertMode.get()}",
        model.preparationScript.get(), model.cleanupScript.get(), model.extraJars.get(),
    )

    /** DEC Q171, Q178: the channel's templates in use, the catalog and the fixed choices; nothing selected yet. */
    @Test
    fun openingReadsTheTemplatesAndTheChoicesThenShowsTheWindow() {
        model.open()

        assertEquals(listOf("list UC1"), templates.calls)
        assertEquals(listOf("fx"), opened)
        assertEquals(listOf("Let's Play", "Vlog"), model.entries.toList())
        assertEquals(listOf("Gaming", "Menschen & Blogs"), model.categoryChoices.toList())
        assertEquals(listOf("Deutsch", "Englisch"), model.languageChoices.toList())
        assertEquals(listOf("Öffentlich", "Nicht sichtbar", "Privat"), model.privacyChoices)
        assertEquals(listOf("Standard-Youtube-Lizenz", "Creative-Commons - Namensnennung"), model.licenseChoices)
        assertEquals(-1 to false, model.selected.get() to model.editable.get())
    }

    /** DEC Q171: selecting reads the template and fills every field of the window. */
    @Test
    fun selectingFillsEveryField() {
        model.open()

        model.select(0)

        assertEquals("template 1", templates.calls.last())
        assertEquals(
            listOf(
                "Let's Play", "Teil <nummer>", "Beschreibung", "lp, spiel", "/t.png", "1 1 0 1", "false true false true", "true true true",
                "p()", "c()", "/a.jar",
            ),
            fields(),
        )
        assertEquals(true to false, model.editable.get() to model.dirty.get())
    }

    /** DEC Q163: without a connected channel the window does not open. */
    @Test
    fun withoutAChannelTheWindowDoesNotOpen() {
        accounts.overview = AccountOverview(emptyList(), null)

        model.open()

        assertEquals(emptyList(), opened)
    }

    /** CS6 test 1, P4, P5: a ticked template asks once, shows the checking text meanwhile, then the check's message. */
    @Test
    fun onWindowsATickedTemplateAsksForTheRequirementsOnceAndShowsTheirMessage() {
        templates.templates[0] = letsPlay.copy(legacyCSharp = true)
        templates.templates[1] = templates.templates[1].copy(legacyCSharp = true)
        val missing = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.ROSLYN, "Microsoft.CodeAnalysis.dll")
        legacy.answer = missing
        val windows = legacyModel(windows = true)
        var meanwhile = ""
        legacy.onRequirements = { meanwhile = windows.legacyCSharp.message.get() }
        windows.open()

        windows.select(1)
        val shown = windows.legacyCSharp.message.get()
        windows.select(0)

        assertEquals(messages.text("legacyCSharp.checking"), meanwhile)
        assertEquals(LegacyCSharpTexts.message(missing, messages), shown)
        assertEquals(listOf("requirements"), legacy.calls)
        assertEquals(true, windows.legacyCSharp.available.get())
    }

    /** CS6 test 1, test 2: met requirements show nothing, nor does a box that is unticked; an unticked template asks nothing. */
    @Test
    fun metRequirementsAndAnUntickedBoxShowNoMessage() {
        val windows = legacyModel(windows = true)
        windows.open()
        windows.select(1)
        val untickedCalls = legacy.calls.toList()

        windows.legacyCSharp.ticked.set(true)
        val met = windows.legacyCSharp.message.get()
        legacy.answer = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.DOTNET, "x")
        windows.legacyCSharp.ticked.set(false)

        assertEquals(listOf(emptyList(), listOf("requirements")), listOf(untickedCalls, legacy.calls))
        assertEquals("" to "", met to windows.legacyCSharp.message.get())
    }

    /** CS6 test 3, Q362: on macOS and Linux no box; a template with the flag shows the check's WINDOWS message. */
    @Test
    fun onOtherSystemsThereIsNoBoxButAFlaggedTemplateShowsTheMessage() {
        templates.templates[1] = templates.templates[1].copy(legacyCSharp = true)
        val windowsOnly = ink.stroh.stfuok.core.domain.LegacyCSharpCheck.Missing(ink.stroh.stfuok.core.domain.LegacyCSharpRequirement.WINDOWS, "Linux")
        legacy.answer = windowsOnly
        val linux = legacyModel(windows = false)
        linux.open()

        linux.select(1)

        assertEquals(false, linux.legacyCSharp.available.get())
        assertEquals(LegacyCSharpTexts.message(windowsOnly, messages), linux.legacyCSharp.message.get())
    }

    /** CS6 test 4, P7, P8: the C# functions only on Windows while ticked; the JAR tab becomes the assemblies with the box. */
    @Test
    fun theBoxShowsTheCSharpFunctionsAndTurnsTheJarsIntoAssemblies() {
        fun state(choice: LegacyCSharpChoice) = listOf(
            "${choice.functionsShown.get()}", choice.jarsTitle.get(), choice.addJarText.get(), choice.chooserTitle.get(), "${choice.chooserFilter.get()}",
        )
        val windows = legacyModel(windows = true).legacyCSharp
        val linux = legacyModel(windows = false).legacyCSharp

        val unticked = state(windows)
        windows.ticked.set(true)
        linux.ticked.set(true)

        assertEquals(listOf("false", "Referenzierte JARs", "JAR hinzufügen...", messages.text("templates.choose.jar"), "null"), unticked)
        assertEquals(listOf("true", "Referenzierte Assemblies", "Assembly hinzufügen...", "Assembly-Datei wählen", "*.dll"), state(windows))
        assertEquals("false", state(linux).first())
    }

    /** CS6 test 2, P3: the box is a change of the scripts; it is saved with them and "Verwerfen" restores it. */
    @Test
    fun theLegacyCSharpBoxIsSavedWithTheScriptsAndDiscardRestoresIt() {
        model.open()
        model.select(1)

        model.legacyCSharp.ticked.set(true)
        val dirty = model.dirty.get()
        templates.calls.clear()
        model.save()
        val ticked = templates.templates[1].legacyCSharp
        model.legacyCSharp.ticked.set(false)
        model.discard()
        val restored = model.legacyCSharp.ticked.get()
        model.legacyCSharp.ticked.set(false)
        model.save()

        assertEquals(listOf(true, true, true, false), listOf(dirty, ticked, restored, templates.templates[1].legacyCSharp))
        assertEquals(true, "updateScripts 2" in templates.calls)
    }

    /** CS3 P3: saving changed scripts keeps the template's Legacy C# Support flag (the UI has no control for it before CS6). */
    @Test
    fun savingChangedScriptsKeepsTheLegacyCSharpFlag() {
        templates.templates[1] = templates.templates[1].copy(legacyCSharp = true)
        model.open()
        model.select(1)
        model.cleanupScript.set("aufräumen()")

        model.save()

        assertEquals(listOf("aufräumen()", "true"), templates.templates[1].let { listOf(it.cleanupScript, "${it.legacyCSharp}") })
    }

    /** DEC Q167, Q171: "Speichern" sends every value, the scripts only when they changed, and reads the list again. */
    @Test
    fun savingSendsTheValuesAndChangedScriptsThenReadsAgain() {
        model.open()
        model.select(1)
        model.name.set("Vlog neu")
        model.privacy.set(0)
        model.category.set(1)
        model.cleanupScript.set("aufräumen()")
        val dirtyBefore = model.dirty.get()
        templates.calls.clear()

        model.save()

        assertEquals(listOf("update Vlog neu", "updateScripts 2", "list UC1", "template 2"), templates.calls)
        val saved = templates.templates[1]
        assertEquals(listOf("Vlog neu", "PUBLIC", "22", "aufräumen()"), listOf(saved.name, saved.privacy.name, "${saved.categoryId}", saved.cleanupScript))
        assertEquals(listOf("Let's Play", "Vlog neu"), model.entries.toList())
        assertEquals(true to false, dirtyBefore to model.dirty.get())
    }

    /** DEC Q169: a refused save names the fields in German and keeps what was typed. */
    @Test
    fun aRefusedSaveNamesTheFieldsAndKeepsTheInput() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        model.open()
        model.select(0)
        model.title.set("Teil <nummer")
        templates.refusal = UseCaseError(ErrorCode.INVALID_TEMPLATE, listOf("title", "thumbnail"))

        model.save()

        assertEquals(listOf("fx Bitte überprüfe folgende Felder: Titel, Thumbnail"), errors)
        assertEquals("Teil <nummer" to true, model.title.get() to model.dirty.get())
    }

    /** DEC Q171: "Verwerfen" puts the stored values back. */
    @Test
    fun discardingPutsTheStoredValuesBack() {
        model.open()
        model.select(0)
        model.title.set("anders")
        model.expertMode.set(false)

        model.discard()

        assertEquals(listOf("Teil <nummer>", "true", "false"), listOf(model.title.get(), "${model.expertMode.get()}", "${model.dirty.get()}"))
    }

    /** DEC Q167, Q39f: "+" creates a template with the given name and the German script headers, then selects it; no name adds nothing. */
    @Test
    fun addingCreatesATemplateWithTheScriptHeadersAndSelectsIt() {
        model.open()
        templates.calls.clear()

        model.add(null)
        model.add("Shorts")

        val created = templates.templates.last()
        assertEquals(listOf("create Shorts", "updateScripts 4", "list UC1", "template 4"), templates.calls)
        assertEquals(
            listOf(messages.text("templates.header.preparation"), messages.text("templates.header.cleanup"), messages.text("templates.header.jars")),
            listOf(created.preparationScript, created.cleanupScript, created.extraJars),
        )
        assertEquals(false, created.legacyCSharp)
        assertEquals(2 to "Shorts", model.selected.get() to model.name.get())
    }

    /** DEC Q167: "⁂" duplicates and selects the copy; "↑" "↓" move and the selection follows. */
    @Test
    fun duplicatingAndMovingKeepTheRightTemplateSelected() {
        model.open()
        model.select(0)

        model.duplicate()
        val copy = model.selected.get() to model.name.get()
        model.moveUp()

        assertEquals(2 to "Let's Play (Kopie)", copy)
        assertEquals(listOf("Let's Play", "Let's Play (Kopie)", "Vlog"), model.entries.toList())
        assertEquals(1 to "Let's Play (Kopie)", model.selected.get() to model.name.get())
        model.moveDown()
        assertEquals(2, model.selected.get())
    }

    /** DEC Q168, Q178: "-" and "x" (asked by the view) move templates to the recycle bin; nothing stays selected. */
    @Test
    fun removingMovesTemplatesToTheRecycleBin() {
        model.open()
        model.select(1)

        model.remove()
        val afterOne = model.entries.toList() to model.editable.get()
        model.removeAll()

        assertEquals(listOf("Let's Play") to false, afterOne)
        assertEquals(emptyList(), model.entries.toList())
        assertEquals(setOf(TemplateId(1), TemplateId(2), TemplateId(3)), templates.binned)
    }

    /** Old W6 counters: "Länge Titel: n / 100 Zeichen", description 5000, tags 500. */
    @Test
    fun theCountersFollowTheTexts() {
        model.open()
        model.select(0)

        model.tags.set("a, b")

        assertEquals(
            listOf("Länge Titel: 13 / 100 Zeichen", "Länge Beschreibung: 12 / 5000 Zeichen", "Länge Tags: 4 / 500 Zeichen"),
            listOf(model.titleCount.get(), model.descriptionCount.get(), model.tagsCount.get()),
        )
    }

    /** DEC Q170, analysis/06 1.4: planned videos get the placeholder fields; unused values go; "Alles ausgefüllt"; saved along. */
    @Test
    fun plannedVideosFollowThePlaceholdersAndAreSaved() {
        templates.templates[0] = letsPlay.copy(
            description = "<ort>", plannedVideos = listOf(PlannedVideo("Teil 1", mapOf("nummer" to "1", "alt" to "x")), PlannedVideo("Teil 2", emptyMap())),
        )
        model.open()
        model.select(0)

        model.refreshPlannedFields()
        val first = model.plannedFields(0)
        model.setPlannedField(0, "ort", "Höhle")
        model.addPlanned("Teil 3")
        model.removePlanned(1)
        model.save()

        assertEquals(listOf("nummer=1 false", "ort= true"), first.map { "${it.name}=${it.value} ${it.multiLine}" })
        assertEquals(listOf("Teil 1 true", "Teil 3 false"), model.planned.map { "${it.name} ${it.complete}" })
        assertEquals(
            listOf(PlannedVideo("Teil 1", mapOf("nummer" to "1", "ort" to "Höhle")), PlannedVideo("Teil 3", mapOf("nummer" to "", "ort" to ""))),
            templates.templates[0].plannedVideos,
        )
        model.clearPlanned()
        assertEquals(emptyList(), model.planned.toList())
    }

    /** DEC Q183, TemplateForm.cs:411-433: "Video geplant veröffentlichen" only for "Privat"; another value unticks it. */
    @Test
    fun publishingAtATimeNeedsPrivateAndOtherValuesUntickIt() {
        templates.templates[1] = templates.templates[1].copy(privacy = Privacy.PRIVATE, shouldPublishAt = true)
        model.open()
        model.select(1)
        val filled = listOf(model.shouldPublishAt.get(), model.publishAtEnabled.get(), model.dirty.get())

        model.privacy.set(1)

        assertEquals(listOf(true, true, false), filled)
        assertEquals(listOf(false, false, true), listOf(model.shouldPublishAt.get(), model.publishAtEnabled.get(), model.dirty.get()))
        model.privacy.set(2)
        assertEquals(false to true, model.shouldPublishAt.get() to model.publishAtEnabled.get())
    }

    private val monday = PublishTime(DayOfWeek.MONDAY, LocalTime.parse("18:00"), 0)
    private val sunday = PublishTime(DayOfWeek.SUNDAY, LocalTime.parse("09:05"), 3)

    private fun slotRows() = model.slots.map { "${it.day} | ${it.time} | ${it.skip}" }

    /** TemplateForm.cs:532-538: the publish times as rows of weekday, time and days to skip. */
    @Test
    fun thePublishTimesAreShownAsRows() {
        templates.templates[1] = templates.templates[1].copy(publishTimes = listOf(monday, sunday))
        model.open()

        model.select(1)

        assertEquals(listOf("Montag | 18:00 Uhr | 0 Tage", "Sonntag | 09:05 Uhr | 3 Tage"), slotRows())
        model.select(0)
        assertEquals(emptyList(), slotRows())
    }

    /** TemplateForm.cs:490-520: "Hinzufügen" appends one publish time, "Täglich" seven from Monday to Sunday. */
    @Test
    fun addingAppendsOnePublishTimeOrSevenForDaily() {
        model.open()
        model.select(1)

        model.addSlot(7, LocalTime.parse("18:00"))
        val one = slotRows()
        val dirty = model.dirty.get()
        model.addSlot(0, LocalTime.parse("09:30"))

        assertEquals(listOf("Täglich", "Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"), model.weekdayChoices)
        assertEquals(listOf("Sonntag | 18:00 Uhr | 0 Tage"), one)
        assertEquals(true, dirty)
        assertEquals(
            listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag").map { "$it | 09:30 Uhr | 0 Tage" },
            slotRows().drop(1),
        )
    }

    /** TemplateForm.cs:770-822: "+1" "+7" add days to skip to the selected times, "-1" "-7" take them away, never below 0. */
    @Test
    fun theSkipButtonsChangeTheSelectedTimesButNeverBelowZero() {
        templates.templates[1] = templates.templates[1].copy(publishTimes = listOf(monday, sunday, monday))
        model.open()
        model.select(1)

        model.skip(listOf(0, 1), 7)
        val week = slotRows().map { it.substringAfterLast("| ") }
        model.skip(listOf(1), 1)
        model.skip(listOf(0, 1, 2), -7)
        val back = slotRows().map { it.substringAfterLast("| ") }
        model.skip(listOf(0, 1), -1)

        assertEquals(listOf("7 Tage", "10 Tage", "0 Tage"), week)
        assertEquals(listOf("0 Tage", "4 Tage", "0 Tage"), back)
        assertEquals(listOf("0 Tage", "3 Tage", "0 Tage"), slotRows().map { it.substringAfterLast("| ") })
        assertEquals(true, model.dirty.get())
    }

    /** TemplateForm.cs:830-890: "↑" "↓" move each selected time past an unselected neighbour; the selection moves along. */
    @Test
    fun movingShiftsTheSelectedTimesAndKeepsThemSelected() {
        val times = (1..4).map { PublishTime(DayOfWeek.of(it), LocalTime.parse("18:00"), 0) }
        templates.templates[1] = templates.templates[1].copy(publishTimes = times)
        model.open()
        model.select(1)

        val atTheTop = model.moveSlots(listOf(0), up = true)
        val dirtyAtTheTop = model.dirty.get()
        val up = model.moveSlots(listOf(1, 2), up = true)
        val afterUp = slotRows().map { it.substringBefore(" |") }
        val down = model.moveSlots(listOf(0, 3), up = false)

        assertEquals(listOf(0) to false, atTheTop to dirtyAtTheTop)
        assertEquals(listOf(0, 1), up)
        assertEquals(listOf("Dienstag", "Mittwoch", "Montag", "Donnerstag"), afterUp)
        assertEquals(listOf(1, 3), down)
        assertEquals(listOf("Mittwoch", "Dienstag", "Montag", "Donnerstag"), slotRows().map { it.substringBefore(" |") })
        assertEquals(true, model.dirty.get())
    }

    /** TemplateForm.cs:737-765: "-" removes the selected times, "x" all of them. */
    @Test
    fun removingDropsTheSelectedTimesOrAll() {
        val times = (1..4).map { PublishTime(DayOfWeek.of(it), LocalTime.parse("18:00"), 0) }
        templates.templates[1] = templates.templates[1].copy(publishTimes = times)
        model.open()
        model.select(1)

        model.removeSlots(listOf(0, 2))
        val left = slotRows().map { it.substringBefore(" |") }
        model.clearSlots()

        assertEquals(listOf("Dienstag", "Donnerstag"), left)
        assertEquals(emptyList(), slotRows())
        assertEquals(true, model.dirty.get())
    }

    /** DEC Q167: "Speichern" sends "Video geplant veröffentlichen" and the publish times with the other values. */
    @Test
    fun savingSendsThePublishSettings() {
        model.open()
        model.select(1)
        model.privacy.set(2)
        model.shouldPublishAt.set(true)
        model.addSlot(1, LocalTime.parse("18:00"))
        templates.calls.clear()

        model.save()

        assertEquals("update Vlog", templates.calls.first())
        assertEquals(true to listOf(monday), templates.templates[1].shouldPublishAt to templates.templates[1].publishTimes)
    }

    /** DEC Q182: "Veröffentlichungsdatum nächstes Video" is sent after the values, only when it changed. */
    @Test
    fun aChangedNextUploadDateIsSentAfterTheValues() {
        model.open()
        model.select(0)
        val filled = model.nextUpload.get()
        model.nextUpload.set(java.time.LocalDateTime.parse("2026-12-20T18:00"))
        val dirty = model.dirty.get()
        templates.calls.clear()

        model.save()

        assertEquals(null to true, filled to dirty)
        assertEquals(listOf("update Let's Play", "setNextUploadSuggestion 1 2026-12-20T18:00", "list UC1", "template 1"), templates.calls)
        assertEquals(java.time.LocalDateTime.parse("2026-12-20T18:00"), templates.templates[0].nextUploadSuggestion)
    }

    /** DEC Q169, Q171: a refused save keeps the publish times and the date; "Verwerfen" puts the stored ones back. */
    @Test
    fun aRefusalKeepsThePublishEditsAndDiscardingRestoresThem() {
        val stored = java.time.LocalDateTime.parse("2026-12-20T18:00")
        templates.templates[1] = templates.templates[1].copy(publishTimes = listOf(monday), nextUploadSuggestion = stored)
        model.open()
        model.select(1)
        model.addSlot(7, LocalTime.parse("09:05"))
        model.nextUpload.set(null)
        templates.refusal = UseCaseError(ErrorCode.INVALID_TEMPLATE, listOf("title"))

        model.save()
        val kept = slotRows() to model.nextUpload.get()
        model.discard()

        assertEquals(listOf("Montag | 18:00 Uhr | 0 Tage", "Sonntag | 09:05 Uhr | 0 Tage") to null, kept)
        assertEquals(listOf("Montag | 18:00 Uhr | 0 Tage") to stored, slotRows() to model.nextUpload.get())
        assertEquals(false, model.dirty.get())
    }

    /** DEC Q190, Q194: opening also reads the channel's cached playlists and whether the mail login exists. */
    @Test
    fun openingReadsThePlaylistsAndTheMailLogin() {
        playlists.cached[channel] = listOf(ink.stroh.stfuok.core.domain.Playlist("PL1", "Let's Play", null))
        accounts.overview = accounts.overview.copy(mailLogin = "ich@example.org")
        templates.templates[0] = letsPlay.copy(addToPlaylist = true, playlistId = "PL1")

        model.open()
        model.select(0)

        assertEquals(listOf("playlists UC1"), playlists.calls)
        assertEquals(listOf("Let's Play"), model.playlistTarget.choices.toList())
        assertEquals(true, model.notifications.mailEnabled.get())
    }

    /** A failed playlist read leaves the choice empty; the window still opens. */
    @Test
    fun aFailedPlaylistReadStillOpensTheWindow() {
        playlists.readRefusal = UseCaseError(ErrorCode.PLAYLISTS_NOT_LOADED, listOf("offline"))

        model.open()
        model.select(1)

        assertEquals(listOf("fx"), opened)
        assertEquals(true, model.playlistTarget.noPlaylists.get())
    }

    /** DEC Q171: an edit in either editor marks the template changed; "Verwerfen" puts the stored values back. */
    @Test
    fun editingPlaylistOrNotificationsMarksDirtyAndDiscardRestores() {
        playlists.cached[channel] = listOf(ink.stroh.stfuok.core.domain.Playlist("PL1", "Let's Play", null))
        model.open()
        model.select(1)
        val dirtyAfter = mutableListOf<Boolean>()

        model.playlistTarget.add.set(true)
        dirtyAfter += model.dirty.get()
        model.discard()
        model.notifications.mail[0].set(true)
        dirtyAfter += model.dirty.get()
        model.discard()
        model.notifications.receiver.set("ich@example.org")
        dirtyAfter += model.dirty.get()
        model.discard()

        assertEquals(listOf(true, true, true), dirtyAfter)
        assertEquals(listOf(false, false, "", false), listOf(model.playlistTarget.add.get(), model.notifications.mail[0].get(), model.notifications.receiver.get(), model.dirty.get()))
    }

    /** PS8 item 28 (DEC Q288): the route of the playlist is shown and saved with the template. */
    @Test
    fun theRouteOfThePlaylistIsShownAndSaved() {
        templates.templates[1] = templates.templates[1].copy(addToPlaylist = true, playlistId = "PL1", playlistViaService = true)
        model.open()
        model.select(1)
        val shown = model.playlistTarget.viaService.get()

        model.playlistTarget.viaService.set(false)
        val dirty = model.dirty.get()
        model.save()

        assertEquals(true to false, shown to templates.templates[1].playlistViaService)
        assertEquals(true, dirty)
        assertEquals(true, model.playlistTarget.serviceReady.get())
    }

    /** DEC Q167, Q191: "Speichern" sends the playlist (also a kept unknown one) and the notification settings. */
    @Test
    fun savingSendsThePlaylistAndTheNotifications() {
        playlists.cached[channel] = listOf(ink.stroh.stfuok.core.domain.Playlist("PL1", "Let's Play", null))
        accounts.overview = accounts.overview.copy(mailLogin = "ich@example.org")
        templates.templates[1] = templates.templates[1].copy(addToPlaylist = true, playlistId = "PLgone")
        model.open()
        model.select(1)
        model.notifications.desktop[0].set(true)
        model.notifications.mail[3].set(true)
        model.notifications.receiver.set("du@example.org")

        model.save()
        val kept = templates.templates[1]
        model.playlistTarget.selected.set(1)
        model.save()

        assertEquals(true to "PLgone", kept.addToPlaylist to kept.playlistId)
        assertEquals(
            ink.stroh.stfuok.core.domain.NotificationSettings(
                desktop = setOf(
                    ink.stroh.stfuok.core.domain.NotificationEvent.VIDEO_FOUND,
                    ink.stroh.stfuok.core.domain.NotificationEvent.UPLOAD_FINISHED,
                    ink.stroh.stfuok.core.domain.NotificationEvent.UPLOAD_FAILED,
                ),
                mail = setOf(ink.stroh.stfuok.core.domain.NotificationEvent.UPLOAD_FAILED),
                mailReceiver = "du@example.org",
            ),
            kept.notifications,
        )
        assertEquals("PL1", templates.templates[1].playlistId)
    }

    /** PS8 item 29: the editor learns on open whether stfu-ok has a playlist service, for the hint of the service route. */
    @Test
    fun theEditorKnowsWhetherThePlaylistServiceIsSetUp() {
        val withoutService = TemplateEditModel(accounts, templates, catalog, playlists, messages, marking("core"), marking("fx"), playlistServiceReady = { false })

        withoutService.open()

        assertEquals(false, withoutService.playlistTarget.serviceReady.get())
    }
}
