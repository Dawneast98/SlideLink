# Agentic AI Usage Record

This project was developed in the supplied local workspace with an agentic coding workflow.

1. The AI inspected the available Java toolchain and the initially empty project folder.
2. It planned a small Java 17 architecture that separates TCP command/state handling, UDP pointer handling, Swing UI, slide rendering, and a headless integration test.
3. It created the source code, Windows build/run scripts, default-slide generator, and documentation directly in the project folder.
4. It compiled the source with Java 17 compatibility, ran real localhost TCP/UDP tests, analyzed the resulting compiler/runtime output, and fixed the discovered test-lambda, JDK-path, full-screen window-lifecycle race, and start-window lifecycle issues before preparing the final JAR and ZIP.

The AI was used as a development assistant, not as a runtime feature of SlideLink. The application itself uses only Java standard-library networking and Swing; it makes no AI API call, uses no external library, and sends no data to an external service.
