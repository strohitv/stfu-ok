package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.ScriptSessions
import ink.stroh.stfuok.core.application.TemplateEvaluator
import ink.stroh.stfuok.core.application.VideoQueuing
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

/** A VideoQueuing on a fake script engine, for tests that are not about scripts. */
fun testVideoQueuing(
    queue: QueueRepository,
    events: EventBus,
    templates: TemplateRepository = InMemoryTemplateRepository(),
    scripts: FakeScriptPort = FakeScriptPort(),
    log: System.Logger = RecordingLogger(),
): VideoQueuing {
    val evaluator = TemplateEvaluator(scripts, PathRules.LINUX, log)
    return VideoQueuing(queue, events, evaluator, ScriptSessions(evaluator, templates, events))
}
