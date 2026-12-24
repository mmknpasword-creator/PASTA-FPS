# Device test procedure (for the OPPO A6x)

Use this only after a Gradle build has produced an APK and the build log is recorded in TEST_REPORT.md.
Nothing here has been run yet.

## A. Before testing
1. Build: `./gradlew assembleDebug` must finish. Record the APK path and its size.
2. Install the debug APK. Allow installs from your file manager if asked.
3. Record the device: Android version (Settings > About phone), ColorOS version, model.

## B. Core app without Shizuku (must pass before anything else)
1. Open PASTA FPS. It should show the Gaming Space tab with no permission dialogs.
2. Add an installed app. Open its Game Focus. Save a profile. Confirm "Applied to the device" shows 0.
3. Launch a game. Confirm the launch is recorded and "history" updates.
4. Open Game Turbo. Press Refresh measurements. Confirm CPU, GPU, and FPS show Unavailable.
5. Confirm the app launches normally with Shizuku NOT installed.

## C. Shizuku absent
1. Open Overview, then Shizuku Control.
2. Expected: "Shizuku app: Not installed", the connection shows it is not installed, and the Request button is disabled.
3. Expected: no permission prompt appears anywhere.

## D. Shizuku installed, not running
1. Install Shizuku. Open Shizuku Control again and press Check status.
2. Expected: installed, service "not connected yet or not running".
3. Press each Run button. Expected: all denied ("Shizuku is not connected").

## E. Wireless Debugging setup (follow the on-screen steps)
1. Complete the steps shown in the app. Record each step's result.
2. Start Shizuku through Wireless debugging.
3. Press Check status. Expected: service connected, identity **ADB shell (UID 2000)**, and the app must **not** say Root.

## F. Authorization
1. Press Request Shizuku authorization. Shizuku's prompt should appear.
2. Deny once. Expected: status "connected, not authorized". Operations denied.
3. Press Request again and grant. Expected: "connected and authorized"; Run buttons enabled.

## G. Operations
1. Run "Shell identity check". Expected: output like uid=2000(shell), exit code 0.
2. Run "Battery service report" and "Thermal service report". Expected: text output, or a clear failure message. Record whether dumpsys works on this ROM.
3. Confirm the audit log shows each attempt with the output size only, and no output text.

## H. Failure and recovery
1. Stop Shizuku in its app while PASTA FPS is open, then press Check status. Expected: "connection lost" (DISCONNECTED).
2. Start Shizuku again, press Check status. Expected: connected again without restarting PASTA FPS.
3. Reboot the phone. Open PASTA FPS, then Shizuku Control. Record whether Shizuku still runs. Expected: behavior matches the docs ("may need to be started again").

## I. Stress
1. Press Run on one operation repeatedly 20 times. Expected: no crash; audit log stays at 50 or fewer entries.
2. Rotate the screen during an operation. Expected: no crash, result still shown.

## Record for each step
Step, Pass or Fail, Android and ColorOS version, what you saw, and a screenshot if it failed. Send the record back before any new feature work starts.
