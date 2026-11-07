# Ghost Hunter Client QA

## Reproduction

```powershell
.\gradlew.bat clean build --console=plain --warning-mode all
.\gradlew.bat runClientGameTest --console=plain --warning-mode all
```

The client test uses a disposable singleplayer save and Minecraft's offline developer mode. It exercises the default SDL Right Shift binding through Fabric's input test API.

## Defects found and fixed

| Defect | Root cause | Fix | Regression check |
| --- | --- | --- | --- |
| Generated mod registered common code and the wrong ID | The template used its project name and sample entrypoints | Set the ID to `ghosthunter`, removed sample classes and registered a client-only initializer and mixins | Clean build and release JAR metadata inspection |
| 26.3 client API compile errors | Several interfaces changed since the published 26.2 guide, including key type and HUD chat handling | Verified official 26.3 class signatures, used SDL keyboard mappings, and routed output to client system chat | Strict compilation and live Right Shift/Escape test |
| Test launcher could not fetch assets | Loom received incomplete responses from Mojang's asset CDN | Downloaded the missing assets again and verified byte lengths and SHA-1 hashes against the official asset index | Loom asset task and clean client launch |
| Freecam could leave an invalid camera attached | Vanilla entity equality reads the numeric ID, which a detached camera entity never receives | Compare the camera by identity, restore the player camera on cleanup, and exclude detached-camera state and the local player from automated attacks | Live Freecam detach and restore checks |
| Blink disconnected the client during rapid toggles | Minecraft 26.3 accepts one position update per client tick frame. Replaying the entire movement queue sent multiple positions in one frame | Coalesce pending input and position. Send the latest sample just before the next vanilla tick-end marker | Walking while Blink is enabled, releasing it and checking the connection, plus the seeded toggle soak |
| Long ClickGUI labels clipped | Module labels used fixed-scale text on narrow panels | Fit labels to row width and use a row height that displays all modules at the default 854×480 test window | Screenshot pixel assertion and manual visual inspection |
| Startup reported OSHI and authentication errors in the test client | Windows performance counters were unavailable and the development launch token triggered Minecraft service calls | Use OSHI's supported PDH fallback and Minecraft's offline developer mode for the test launch | Raw client log inspection |
| Test harness supplied an invalid anisotropy value | The pinned Fabric client test fixture sets the anisotropy bit to zero, while this 26.3 build validates against a minimum of one | Supply a valid value at the offending test-fixture call. The fixture exists only in the game test source set | Raw client log inspection and JAR content check |

## Analysis exceptions

- Javac uses `-Xlint:all,-classfile -Werror`. The disabled category covers dependency classfile diagnostics from JOML type annotations and Gson's optional Error Prone annotation metadata. Source warnings remain fatal.
- Error Prone recognizes vanilla entity equality, which can reuse a network ID after respawn. The instance checks in lifecycle code use identity and suppress that specific diagnostic. Mixin callbacks suppress unused-method and unused-parameter diagnostics because Minecraft calls them after weaving.
- The SpotBugs filter is limited to runtime-transformed mixin casts and fields and intentionally shared client service and entity references. Collection-valued records copy their input lists.
- The SpotBugs Gradle plugin 6.5.13 calls deprecated `Configuration.setVisible(boolean)`. Gradle 9.8.2 reports this third-party deprecation even when all checks pass.

## Verification limits

The supplied reference was a written description. The screenshot check verifies the Render panel's active-row location and blue pixel value, and the screenshot was inspected for the specified order, stacked World panel, labels, and color. It cannot establish pixel equivalence to an unavailable image. The seeded soak checks lifecycle and fault isolation. It does not measure long-duration heap retention or verify every gameplay action against remote servers.

## Final results

| Gate | Result | Evidence |
| --- | --- | --- |
| Clean build | Successful, 17 tasks executed, zero compiler warnings and errors | [Gradle output](qa/clean-build.log) |
| JUnit and jqwik | 12 unit tests and six properties passed. The properties checked 7,000 generated inputs in total | [JUnit XML](qa/TEST-dev.ghosthunter.client.CoreTest.xml), [jqwik XML](qa/TEST-dev.ghosthunter.client.FuzzTest.xml) |
| Static analysis | Error Prone, Checkstyle and SpotBugs passed | [Gradle output](qa/clean-build.log) |
| Fabric Client GameTest | 74/74 module lifecycles, 300 seeded toggles, walking and releasing Blink, Right Shift and Escape, dimension change, death and respawn, corrupt-profile recovery and same-save rejoin passed | [GameTest output](qa/client-gametest.log) |
| Client log | Zero ERROR entries, uncaught exceptions or mixin application failures. The malformed-profile warning was expected | [Raw client log](qa/latest.log) |
| ClickGUI | 854×480 screenshot with the blue active row, all 74 labels and the World panel below Misc | [Screenshot](qa/ghosthunter-clickgui.png) |

The development launch reported benign warnings for the empty common classes directory, Windows performance counters, offline chat keys, the vanilla end-of-frame post effect and the integrated server falling behind briefly during dimension generation. The raw log retains these messages.

## Artifact checksums

```text
3b0cd98ce1dfdff9c15ffa58d574ccece5b8c8f2246ccf35ca3b9f2a6c9ade75  ghosthunter-1.0.0.jar
7f013bb3080e3e5d3d18dc53dfe42f38d45f6e2848318258144693c7bcba2bc7  ghosthunter-1.0.0-sources.jar
```
