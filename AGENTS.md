# Repository Guidelines

## Project Overview

LiquidBounce Ultralight is a GPL-3.0 add-on for [LiquidBounce](https://github.com/CCBlueX/LiquidBounce) (Fabric, Minecraft 26.3).
It offers [Ultralight](https://ultralig.ht) 2.0 as a browser backend. The add-on is Kotlin (`src/main`) and talks to
Ultralight through [Ultralight Java Reborn](https://github.com/CCBlueX/ultralight-java-reborn) (`net.janrupf.ujr`). The
client's rules in its [AGENTS.md](https://github.com/CCBlueX/LiquidBounce/blob/main/AGENTS.md) hold here too; this file
only adds what differs.

## Architecture & Data Flow

```mermaid
flowchart LR
    LB["LiquidBounce BrowserBackendManager"] -->|"update() every frame"| BE["UltralightBrowserBackend"]
    RT["UltralightRuntime"] -->|"SDK and natives, downloaded once"| BE
    BE -->|"update, refreshDisplay, render"| UL["UltralightRenderer"]
    UL -->|"command lists"| GD["UltralightGpuDriver"]
    GD -->|"render passes"| MC["the game's renderer"]
    BR["UltralightBrowser"] -->|"render target of its view"| GD
    BR -->|"BrowserTexture"| LB
```

- Everything runs on the game's render thread, Ultralight is not thread-safe. What a page computes and draws is
  time of the game's frame.
- Ultralight draws through `UltralightGpuDriver` straight into textures of the game's renderer, on OpenGL and on
  Vulkan. Its shaders are read from the downloaded SDK by `UltralightPipelines`; they may only be used with
  Ultralight and are never committed.
- A view's display id is the frame rate of its browser's setting. `update()` refreshes a display when its interval
  has passed and only renders then. Ultralight itself animates at 60 frames a second at most.
- Neither Ultralight nor the natives of Ultralight Java Reborn are in the jar. `UltralightRuntime` downloads the SDK
  from Ultralight and the natives from maven.ccbluex.net at the first start, into `LiquidBounce/ultralight/libraries`
  or `LB_BROWSER_LIBRARIES`. The Linux and Windows SDKs need 7-Zip-JBinding to unpack, the macOS one Commons Compress.
- Ultralight cannot start a second time in a game: Ultralight Java Reborn stays bound to the thread after
  `cleanup()`. `stop()` is final, and the add-on does not survive being unloaded from a running game.
- The macOS runners of CI have no GPU, and Apple's software OpenGL needs minutes to compile Ultralight's shaders. The
  macOS game test runs on Vulkan for that reason.

## Key Directories

| Path | What |
|---|---|
| `src/main/kotlin/.../ultralight/backend`, `browser` | `UltralightBrowserBackend`, `UltralightBrowser`, `UltralightInput`: the client's `BrowserBackend` and `Browser`, and SDL keys as Ultralight's |
| `src/main/kotlin/.../ultralight/gpu` | `UltralightGpuDriver` and `UltralightPipelines`: Ultralight's draw calls on the game's renderer |
| `src/main/kotlin/.../ultralight/platform` | What Ultralight asks its host for: files, the clipboard, the log |
| `src/main/kotlin/.../ultralight/runtime` | `UltralightRuntime`: download and unpacking of the SDK and the natives |
| `src/gametest` | The client game test, which also takes the README screenshots, and the benchmark |

## Development Commands

```bash
./gradlew build                  # Kotlin, detekt, ABI check
./gradlew updateKotlinAbi        # after a deliberate change of the public API, commit api/

# in game, headless on Linux
SDL_VIDEO_FORCE_EGL=1 xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest

# game and page FPS in a world, logged as LiquidBounce/Benchmark; the backend is ultralight, cef or none
./gradlew runClientGameTest -Pbenchmark=ultralight
```

- `-PgraphicsBackend=vulkan` starts the game on Vulkan, for the game test and the benchmark alike.
- `-Pgametest.libraries=<dir>` keeps the downloaded SDK between runs, the run directory is wiped every time.

## Code Conventions

- Stay inside the ask and write the least code that fully solves it. Search before adding a helper.
- No comments in new code, in Kotlin and workflows alike. A comment the change moves or edits stays.
- Names are the concept, not the feature glued onto a role word; the package already names the feature. The client's
  own kinds and the implementations of Ultralight's interfaces keep the prefix (`UltralightBrowserBackend`,
  `UltralightGpuDriver`). No `resolve` in names.
- Explicit API mode, everything but `UltralightAddon` is `internal`. detekt runs with the client's config and fails
  the build; fix the code instead of suppressing.
- A value of the game or of a library comes from there, not from a constant of our own.
- A new dependency needs a reason. What Ultralight's license does not let us ship stays a download.
- Game tests and CI jobs get a timeout; anything that starts a JVM gets a heap limit.

## Commits, Pull Requests and Issues

As in LiquidBounce: `type(scope): subject`, lowercase, 2 to 6 words, no body unless the subject leaves the reader
guessing. Scopes here are a system (`linux`, `windows`, `macos`), `ci` or none. One concern per pull request, never a
fix or a feature inside a refactor. A pull request in which an agent wrote code ends with `Agent: <tool> (<model>)`.
No `Co-Authored-By` for an AI tool, and code and docs never mention AI.
