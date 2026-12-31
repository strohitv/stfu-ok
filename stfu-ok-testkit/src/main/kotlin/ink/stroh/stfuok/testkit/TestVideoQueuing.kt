package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.MoveAfterUpload
import ink.stroh.stfuok.core.application.NotificationService
import ink.stroh.stfuok.core.application.PostUploadActions
import ink.stroh.stfuok.core.application.ScriptSessions
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.TemplateSelector
import ink.stroh.stfuok.core.application.VideoQueuing
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** A VideoQueuing on a fake script engine, for tests that are not about scripts. */
fun testVideoQueuing(
    queue: QueueRepository,
    events: EventBus,
    templates: TemplateRepository = InMemoryTemplateRepository(),
    scripts: FakeScriptPort = FakeScriptPort(),
    log: System.Logger = RecordingLogger(),
    watchPaths: WatchPathRepository = InMemoryWatchPathRepository(),
    notifications: NotificationService = testNotifications(),
): VideoQueuing {
    val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
    val sessions = ScriptSessions(evaluator, templates, events)
    return VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, PathRules.LINUX), watchPaths, templates, notifications)
}

/** PostUploadActions on a fake script engine, for upload tests that are not about them. */
fun testPostUploadActions(fs: InMemoryFileSystem, events: EventBus, templates: TemplateRepository = InMemoryTemplateRepository()): PostUploadActions {
    val evaluator = TemplateEvaluator(FakeScriptPort(), PathRules.LINUX, RecordingLogger())
    return PostUploadActions(ScriptSessions(evaluator, templates, events), MoveAfterUpload(fs, PathRules.LINUX, RecordingLogger()))
}

/** A NotificationService on fake ports, for tests that are not about notifications. */
fun testNotifications(): NotificationService = NotificationService(FakeDesktopNotificationPort(), FakeMailNotificationPort(), RecordingLogger())
