# SlideLink

SlideLink is a Java 17 / Swing real-time remote presentation control system for a Computer Networks assignment. It demonstrates why a real application uses both TCP and UDP: reliable presentation commands travel over TCP, while a latency-sensitive laser pointer travels over UDP.

## Features

- TCP server/client connection with newline-delimited message framing.
- Start, end, next, previous, and synchronization commands.
- Current slide-state synchronization and application request/response time measurement.
- UDP laser-pointer coordinates with sequence numbers; delayed or duplicate coordinates are ignored.
- TCP/UDP message counters, real-time logs, connection errors, and clean socket/thread shutdown.
- Adjustable **simulated** UDP loss. It is counted separately from packets lost by an actual network.
- Dark-mode Swing server presentation window and remote controller window.
- Local Demo for `127.0.0.1`, plus IP-address connection for computers on the same LAN.
- Five built-in example slides and loading of multiple PNG/JPG slide files.
- Server full-screen mode.

## Requirements

- Windows
- JDK 17 or newer (a JRE alone is enough to run the supplied JAR)
- No external libraries, database, or Internet connection

## Run

1. Double-click `run.bat`, or run `java -jar SlideLink.jar`.
2. Select **Run local demo** to open a server and a controller connected to `127.0.0.1`.
3. Press **Start**, then **Next** / **Previous** in the controller. Drag in the pointer pad to send UDP coordinates.

To rebuild from sources, run `build.bat`. It compiles with `javac --release 17`, creates five default PNG slides in `assets/example-slides`, and produces `SlideLink.jar`.

### IntelliJ IDEA

Open this folder as a project, set the project SDK to Java 17 or newer, mark `src` as a **Sources Root** if IntelliJ does not do so automatically, then run `slidelink.SlideLinkApp`. No Maven, Gradle, plugin, or external dependency is required.

## Same-LAN use

1. On the presentation PC, launch **Server Presentation** (default TCP `5000`, UDP `5001`).
2. Find the presentation PC's IPv4 address, for example with `ipconfig`.
3. On the controller PC, launch **Remote Controller**, enter that IPv4 address, and click **Connect**.
4. Allow Java through the Windows firewall for private networks if Windows prompts you. Both PCs must be on the same network.

The program starts with `127.0.0.1` as the safe default and never makes an external-network connection by itself.

## Architecture

```text
Remote Controller                       Server Presentation
┌──────────────────┐     TCP 5000      ┌────────────────────┐
│ Start/End/Next   │ ────────────────► │ PresentationState  │
│ Previous commands│ ◄──────────────── │ OK + slide state   │
└──────────────────┘                   └────────────────────┘
          │                                        ▲
          │ UDP 5001: PTR|sequence|x|y             │
          └────────────────────────────────────────┘
                 newest coordinate only
```

### TCP protocol

Each TCP application message is one UTF-8 line, so message boundaries are unambiguous. Commands are `START|id`, `END|id`, `NEXT|id`, `PREV|id`, and `SYNC|id`. The server replies with `OK|id|action|slide|presenting`. The displayed time is the time from sending an application request until its application response arrives. It is **not** a TCP ACK RTT, which is internal to the operating system's TCP implementation.

### UDP protocol

Pointer packets use `PTR|sequence|normalizedX|normalizedY`. UDP is appropriate because a missing old pointer coordinate is better discarded than retransmitted late. The server remembers the latest sequence number and ignores lower/equal sequence packets. The controller's loss slider deliberately drops a packet before sending and increments **simulated loss**; real network loss cannot be known exactly without an acknowledgement protocol, so it is not mislabeled as a simulated drop.

## Wireshark observation

1. Start a Local Demo and open Wireshark on the loopback-capable adapter (Npcap loopback adapter on Windows, if installed), or use two LAN computers and capture the active Ethernet/Wi-Fi adapter.
2. Use the display filter `tcp.port == 5000 || udp.port == 5001`.
3. Click a command to observe TCP stream traffic; use **Follow → TCP Stream** to see the line messages.
4. Drag the pointer pad to observe UDP `PTR` datagrams. Increase the in-app loss slider and notice fewer emitted UDP packets, while the UI labels these as simulated loss.

## Project layout

```text
src/slidelink/network/  TCP/UDP sockets, state, statistics
src/slidelink/ui/       Swing start/server/controller windows
src/slidelink/slides/   Built-in slide generation and image deck
src/slidelink/tests/    Headless loopback integration test
assets/example-slides/  Generated PNG presentation examples
build.bat               Java 17 build + JAR creation
run.bat                 Windows launcher
```

## Automated check

Run `java -jar SlideLink.jar --self-test` after building. It opens real localhost TCP and UDP sockets and checks command processing, pointer delivery, old-sequence rejection, simulated loss, disconnect/reconnect, and empty-host validation. See `TEST_RESULTS.md` for the executed test record.
