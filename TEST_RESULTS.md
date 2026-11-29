# Test Results

Final verification was performed on 2026-11-29 (Asia/Seoul). The installed JDK was `jdk-25.0.4.1`; compilation used `--release 17`, so the output targets Java 17 APIs/class format.

After the English-only text update, the JAR was rebuilt, the localhost TCP/UDP self-test passed again, and the source and documentation were searched for Korean characters with no matches. The regenerated example slide was visually checked.

| Check | Status | Evidence |
|---|---|---|
| Java 17-compatible compilation | PASS | `cmd /c build.bat` completed successfully with `javac --release 17` |
| TCP connection, `START`/`NEXT`/`SYNC`, response, disconnect/reconnect | PASS | Final `java -jar SlideLink.jar --self-test` passed using real localhost sockets |
| UDP pointer send/receive and old sequence rejection | PASS | Self-test delivered a pointer then confirmed a lower sequence was ignored |
| UDP simulated-loss separation | PASS | Self-test used 100% simulation and confirmed the datagram was not sent while the simulation counter incremented |
| Invalid input handling | PASS | Self-test confirmed an empty host is rejected before connection |
| Default-port GUI integration | PASS | Swing UI connected `127.0.0.1:5000`, changed to slide 2 with an 8 ms application response, and showed two UDP packets received on the server |
| Runnable JAR from external folder | PASS | Final JAR-only copy in `%TEMP%\SlideLink-Final-Submission-8d395ddeff4843ed820d39e477a320a1` passed `--self-test` |
| JAR contents | PASS | Verified `META-INF/MANIFEST.MF`, `slidelink/SlideLinkApp.class`, and `example-slides/SlideLink-Example-01.png` |
| Local Demo when ports are free | PASS | Final JAR opened the server and remote-controller windows and automatically connected `127.0.0.1:5000` |
| Full-screen entry and ESC exit | PASS | Final Local Demo stayed connected through full-screen entry and ESC return; this also verified the server was not closed during window reconfiguration |
| PNG/JPG chooser and two-computer LAN firewall path | Manual check required | These depend on selected user files and a second computer/local network/firewall environment |
