# Progress
Last session: 2026-12-08, step B4 done (tag step-B4), merged into main.
Test separation: Failsafe moved from stfu-app to the root pom, so every module
runs *Test/*Tests with Surefire ("mvn test") and *IT with Failsafe
("mvn verify"). Checked: mvn test ran 26 unit tests and no IT; mvn verify
added the 2 ITs.
CI: .github/workflows/ci.yml, matrix ubuntu/windows/macos-latest, Temurin 25,
runner-installed Maven, "mvn -B test". Not run yet (no remote). Directory
monitoring ITs and packaging builds join the matrix in later steps.
After B4, on owner request: Mockito excluded from spring-boot-starter-test
(mockito-core, mockito-junit-jupiter); no test used it.
Last run: mvn clean verify on main green: 26 unit tests (9 testkit, 17 app), 2 ITs.
Next step: B5 (headless startup and test adapter); C1/C2 also unblocked.
