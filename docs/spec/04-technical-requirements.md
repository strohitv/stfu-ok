## Technical requirements
- Language: Kotlin (use the latest stable version and a current LTS JDK;
  state which versions you chose and why).
- Framework: Spring Boot. Use it for dependency injection, configuration and
  application wiring. This is a desktop app, so it must run with a UI and does
  not need a web server unless you can justify one.
- Architecture: hexagonal (ports and adapters).
  - The domain and application core must not depend on Spring, Swing, JavaFX,
    the YouTube client library, JDBC, file watching libraries, credential
    storage libraries, console or terminal libraries, or any other framework.
  - Define inbound ports (use cases) and outbound ports (for example video
    upload, YouTube authorization, credential storage, persistence
    repositories, script execution, directory watching, taskbar progress,
    notifications).
  - Implement the UI, the YouTube client, persistence, the script runtime,
    the credential store, the directory watchers and the taskbar progress as
    adapters.
  - The Swing/JavaFX UI is only ONE inbound adapter. Everything the UI can do
    must be available through inbound ports, so other inbound adapters (a web
    API, a web frontend, a command line interface) can offer the same
    functions later.
  - Types from the YouTube client library must never appear in ports, the
    core or the UI. They stay inside the YouTube adapter, which maps them to
    and from the application's own types.
  - Add architecture tests (for example with ArchUnit) that enforce these
    dependency rules.
- UI: Swing as the host window, with OpenJFX content embedded through JFXPanel.
  All JavaFX windows and views are defined in FXML.
  - Each window or view has an .fxml file under src/main/resources and a
    matching Kotlin controller class. Files must stay compatible with
    Scene Builder.
  - Controllers are created through Spring: configure FXMLLoader with a
    controller factory that resolves controllers from the Spring context, so
    controllers can have injected dependencies. Controllers should be
    prototype-scoped.
  - Controllers belong to inbound adapters. They may only depend on inbound
    ports (use cases) and UI-level view models, never on domain internals,
    outbound adapters or persistence classes. No business logic in controllers.
  - All user-visible text comes from ResourceBundles as described in the
    Internationalization section.
  - Load FXML and touch JavaFX objects only on the JavaFX Application Thread.
    Show how results from background work (uploads, script execution, file
    watching) are passed back to the UI thread safely.
  - Reusable UI parts are "custom components": composite components built
    from existing JavaFX controls using fx:root and FXML (the equivalent of a
    WinForms UserControl). Do NOT implement them as full Control + Skin
    classes unless a part cannot be built from existing controls, and justify
    any such exception.
    - Each component has its own .fxml file, its own Kotlin class, and
      exposes its state as JavaFX properties or accepts a view model.
    - Example component: a video upload item containing a thumbnail, a title
      text, an action button (with a menu for actions such as pause, cancel,
      retry, open), a progress bar and an upload status text.
    - Components must be Scene Builder compatible where possible and usable
      from other FXML files.
    - Components contain presentation logic only. They know nothing about
      domain classes, YouTube, or Spring services.
  - Lists of components: show the upload queue in a ListView (or equivalent)
    with a cell factory that uses the custom component. Do not create one
    heavy node tree per video by hand.
    - Cells are reused by JavaFX, so bind and unbind the item's properties
      correctly in updateItem to avoid stale state and memory leaks.
    - Each list entry is backed by a UI view model (observable properties for
      title, thumbnail, progress, status, available actions). The view model
      lives in the inbound UI adapter, not in the domain.
    - Load thumbnails asynchronously, scale them down, and cache them, so the
      list stays responsive with many videos.
    - Upload progress and status changes arrive from the core through an
      event port, and are applied to the view models on the JavaFX
      Application Thread.
    - Button actions call inbound ports (use cases) through the controller,
      never services directly.
  - Explain how the component, its view model, and the list controller fit
    into the hexagonal structure.
- Build: Maven, using the Maven installation on the machine. Do NOT use the
  Maven wrapper (no mvnw). Document the minimum Maven and JDK versions.
- Scripting: replace C#/reflection scripting with Kotlin scripting through the
  Kotlin Scripting host API with a custom script definition. Do NOT use
  JSR-223. Expose the built-in helper functions to scripts through that script
  definition. Cache compiled scripts. Design the script runtime behind an
  outbound port so it can be swapped later. Mark clearly where sandboxing is
  needed, and propose an approach.

