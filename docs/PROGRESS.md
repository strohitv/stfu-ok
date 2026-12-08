# Progress
Last session: 2026-12-08, step C2 done (tag step-C2), merged into main.
Results: UseCaseResult (Success/Failure), ErrorCode enum (name = stable code,
category, message key), ResultCategory (spec/10 r5 list + PERMISSION_DENIED),
Message(key, parameters); pinned by UseCaseResultTest.
Events: EventBus (core.application) = EventPort (adapters) + EventPublisher
(use cases); per-entity sequence, injected Clock, snapshot = latest event per
entity, progress throttling per subscriber and entity. WatchPathService
publishes WATCH_PATH_ADDED; HeadlessTestClient follows events.
Callers: CallerContext + @RequiresPermission on every *Port method;
PermissionEnforcement.protect (JDK proxy) is the one check; wiring wraps all
ports; new ArchUnit rule enforces tag + caller param. Clock bean is UTC.
Open points (not decided, see README): throwing subscriber reaches the use
case (needs a logging decision); throttled final progress only replaced later.
Last run: mvn clean verify green: 47 unit tests (28 testkit, 19 app), 6 ITs.
