# Shizuku integration (Phase 5, optional module)

Status: **written, not compiled, not run on a device.** Every Shizuku API call is UNVERIFIED against the
pinned version. Tests are written and marked NOT RUN.

## Principles
- **Optional.** Lives in `:feature:shizuku`. PASTA FPS works without Shizuku installed or authorized.
- **Not requested on launch.** The monitor starts only while the Shizuku Control screen is open. Authorization is requested only by the **Request Shizuku authorization** button.
- **Read-only.** The allowlist has three read-only operations. No write, kernel, CPU/GPU frequency, thermal-limit, or security operation exists.
- **No shell from the UI.** Commands are fixed argument lists in `OperationRegistry`. No text input can reach a command.
- **ADB is not root.** UID 2000 is labeled ADB shell. UID 0 is the only value labeled Root.

## Connection states (ConnectionStatus)
| Status | Meaning | Operations |
|---|---|---|
| SHIZUKU_NOT_INSTALLED | The Shizuku app is not installed | Denied (not connected) |
| NOT_RUNNING | Installed, but the service has never connected | Denied (not connected) |
| DISCONNECTED | Connection lost (binder death) | Denied (not connected). Reconnect by restarting Shizuku. |
| UNSUPPORTED_VERSION | Shizuku older than v11 | Denied |
| CONNECTED_NO_PERMISSION | Connected, PASTA FPS not authorized | Denied (no permission) |
| CONNECTED_AUTHORIZED | Connected and authorized | Allowed, if identity is ADB shell or root |

Reconnection: when the service comes back, the binder-received listener refreshes the snapshot and the status returns to CONNECTED_* without restarting PASTA FPS.

## Permission states
NOT_CHECKED (never read), GRANTED, DENIED. A denied request can be retried. If the user chose not to be asked again, PASTA FPS cannot force the prompt; the user must change it in the Shizuku app.

## Identity
| Identity | UID | Shown as | Allowed |
|---|---|---|---|
| ADB_SHELL | 2000 | "ADB shell (UID 2000). This is not root." | Yes |
| ROOT | 0 | "Root (UID 0)" | Yes |
| OTHER_UID | other | "Unexpected UID. No operation will run." | No |
| UNKNOWN | not read | "Identity not read" | No |

A Shizuku started through Wireless Debugging runs as ADB shell, not root. The app never labels that as root.

## Allowlisted operations (read-only)
| Id | Command (fixed) | Output limit | Timeout | Risk | Reversibility |
|---|---|---|---|---|---|
| read_identity | `id` | 512 B | 5 s | None | Not applicable (read-only) |
| read_thermal_dump | `dumpsys thermalservice` | 64 KB | 10 s | None | Not applicable (read-only) |
| read_battery_dump | `dumpsys battery` | 32 KB | 10 s | None | Not applicable (read-only) |

Each operation documents requirements, compatibility, risks, reversibility, and the expected result in the app. The compatibility claims for the OPPO A6x are **not tested**.

### Not implemented (deliberately)
- No operation changes settings, frequencies, governors, thermal limits, DND, brightness, or app state.
- No operation revokes permissions, disables apps, or uninstalls anything.
- Any future write operation needs a written review, a reversibility plan, and a device test before it is added.

## Guard order (decideOperation)
1. Allowlist: the id must exist and its argument list must match a reviewed entry.
2. Connection: status must be CONNECTED_AUTHORIZED.
3. Version: unsupported versions are denied.
4. Identity: ADB_SHELL or ROOT only.
The runner checks the guard, then checks the allowlist again, then runs the fixed command.

## Execution limits
- Output is read through a bounded buffer. Bytes past the limit are read and discarded, and the result is marked truncated.
- A timeout destroys the process and closes its stream.
- Failures are typed results (NOT_CONNECTED, TIMEOUT, START_FAILED, ERROR). Nothing throws to the UI.

## Logging and privacy
- The audit log holds up to 50 entries in memory. Each entry has a time, the allowlisted id, the outcome, the identity, the exit code, and the output **size** in bytes.
- The log never stores command output or user input. An unknown id is logged as the fixed label `UNKNOWN_OPERATION`.
- Output is shown on the Shizuku screen only. It is not written to disk or sent anywhere.
- The log clears when the process ends. Nothing is persisted.

## Setup (shown in the app)
1. Install Shizuku from its official source.
2. Enable Developer options; turn on Wireless debugging.
3. Choose "Pair device with pairing code" and enter the code in the Shizuku app.
4. Start the Shizuku service through Wireless debugging in the Shizuku app.
5. Return to PASTA FPS, press **Check status**, then **Request Shizuku authorization**.

Official guide: https://shizuku.rikka.app/guide/setup/

**Reboot:** after a reboot Shizuku may need to be started again. This depends on the setup and on whether the device is rooted. Stated as "may", not as a guarantee.

**Revoke:** PASTA FPS has no revoke button. Revoke in the Shizuku app's authorized-apps list.

## Unverified API surface
`Shizuku.pingBinder`, `isPreV11`, `getVersion`, `getUid`, `checkSelfPermission`, `requestPermission`, the binder-received (sticky), binder-dead, and request-result listeners, and `Shizuku.newProcess(String[], String[], String)`. All written from memory of the 13.x API. Check each signature against the pinned version before the first build.

## Files
- `domain/`: ShizukuIdentity, ConnectionStatus, OperationRegistry, OperationGuard, AuditLog, OperationRunner.
- `platform/`: ShizukuMonitor (listeners, snapshot, permission request), ShizukuProcessRunner (binds a UserService per command, unbinds after).
- `service/`: IShellService (AIDL), ShizukuShellService (runs inside Shizuku's process; re-checks the allowlist, limits, and timeout), ShellProtocol (pure rules and reply mapping).

## Why a UserService
CI run #2 showed `Shizuku.newProcess` is private in 13.1.5. The supported route is a UserService bound through `Shizuku.bindUserService`. The same allowlist, 512 B to 64 KB output limits, and timeouts apply, enforced in the service.
- `ui/`: ShizukuControlViewModel, ShizukuControlScreen.
- Manifest: `<queries>` for the Shizuku package; the official ShizukuProvider (requests no permission).
