# FF8Recomp Enhanced — phase 1 developer preview

Source-based experimental change, not a Junction VIII texture mod. The GitHub Actions workflow attempts a debug APK build.
Base: user-supplied FF8Recomp 0.4.31, commit
2ce463a9c4b9e268e37295ba8ad1120504a79344 (as recorded in the source archive).
Original source and licensing are preserved. This prototype is not endorsed
by the upstream developer or Square Enix.

## What is implemented

- Launcher, Game rules → Battles → Smart Battle Speed (experimental).
  Off by default. When enabled, the selected boost remains selected while
  FFNx's effective speed multiplier is reduced to 1x during interactive
  battle command/list/target windows (or the main in-game menu). The
  selected speed returns on leaving those states. No change to FPS selection.
- A confirm guard prevents a continuously held FF8 XInput A/OK (0x1000)
  from confirming a different interactive battle window or the next
  character. It observes the actual game's state, not the Android key
  repeat events. Physical and injected touch presses are combined first.
- Speed button and speed icon report the selected boost, not the temporary
  effective rate.

This is a conservative prototype. When an enemy animation plays at the
same time as a command window is open, the global speed may stay at 1x.
It does not promise independent per-animation speed, a pause in ATB, or
complete protection for every special Limit Break. It guards standard A
confirm mappings. The original game uses several different input states;
on-device tests are required to validate window detection, clock timing
and custom controls. It does not change the save file format.

## Locally verified

- C++ isolated policy tests for 1.5x → 1x → 1.5x, disabled mode, confirm
  held across command/target, magic/list target, and next-turn transitions.
- Python patch scripts parsed successfully; source diff whitespace checks.
- Full engine build, APK installation, portrait rendering and live game
  behavior have NOT been verified. The workspace does not have the
  project's Windows SDK/NDK/MSBuild/dependency toolchain or retail game files.
  FFNx's exact pinned dependency is not included in the uploaded source.

To run the policy test on a computer with a C++ compiler:
```sh
c++ -std=c++11 -Wall -Wextra -Werror tests/smart_battle/test_smart_battle.cpp -o smart_battle_test
./smart_battle_test
```

## Developer build

Use the original README's Building the APK instructions on a suitable
Windows build machine. After extracting this project, run
`bash tools/build_all.sh` in Git Bash with the documented dependencies.
Use a fresh build directory; ensure the FFNx edits have applied.
No game data is shipped in this source package. The user's own Steam
copy is generated/linked on the device by the original launcher.

The Enhanced test build uses the Android application ID
`com.ff8recomp.enhanced` and the label FF8Recomp Enhanced, while retaining
the Java/JNI namespace. It is intended to install alongside the official
app; this has not yet been tested on a Thor. It has separate app storage.
Do NOT uninstall the official app or point the test build at the same
custom storage/mods folder. Import the original Steam game files again
or use separate copies. Back up and copy normal in-game saves for tests;
do not sync experimental saves to Steam Cloud. The official APK's
updater is not used; Enhanced checks releases on this fork. The debug
signing key may differ between CI runs, so back up the test data before
future Enhanced APKs. The upstream app and its data should remain intact.

The GitHub Actions workflow uses a Windows runner and the original build
scripts to attempt an APK build without any game files. A fresh run may
take several hours. This build workflow has not been verified yet.
If the job succeeds, download and extract the APK artifact on the run
page. Open the Enhanced app (not the official FF8Recomp), import your
own game, then try the acceptance checklist below.

## On-device acceptance checklist (before enabling widely)

1. Start with the option off, load an ordinary save, and confirm that
   unmodified behavior and 1x/1.5x speed switching still work.
2. Enable the option in Game rules → Battles, relaunch, select 1.5x.
3. In a multi-enemy encounter, hold A when selecting Attack. The target
   screen should remain open; release A, change target, and press A again.
4. Test Magic, Draw (Stock/Cast), Item and GF lists, targeting allies,
   switching characters, Cancel, Limit Breaks, and skipped/empty turns.
5. Repeat on the original top-screen menu and the touch battle menu.
6. Verify that attack animations resume the selected boost when no menu
   is open; verify field movement, menu opening, saves and load states,
   and toggling the boost during selection. Try both supported editions
   and the user's 30 FPS battle setting. Check for audio/clock jumps.
7. Test mod profiles and missing portraits with mods disabled and enabled.
8. Revert the experimental option if any regression occurs.

## Next phases (not implemented in this preview)

- Free battle camera: orbit/tilt/zoom with controller or touchscreen;
  integrate after identifying the camera's live position/look-at and
  validated renderer hook in both game editions. Existing
  src/ffnx_port/savestate_ffnx.cpp already handles a battle effect camera
  wrapper, but this does not itself provide a manual camera.
- Interactive bottom-screen GF assignment, magic junction, GF learning,
  inventory/healing and party arrangement. The current touch battle
  interface drives the game's existing cursor; use a comparable checked
  operation path for out-of-battle menus rather than mutating savemap
  fields without invoking the game's stat/ability recalculation.
- Diagnose missing character portraits with a screenshot and the edition.
  Portraits.java extracts bottom-screen images from the player's own
  files; DS View intentionally hides cards when the top-screen menu
  shows the party. Verify the specific missing images before changing
  texture handling or layout.
