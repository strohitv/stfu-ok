package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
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
): VideoQueuing {
    val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
    val sessions = ScriptSessions(evaluator, templates, events)
    return VideoQueuing(queue, events, evaluator, sessions, TemplateSelector(templates, PathRules.LINUX), watchPaths)
}
