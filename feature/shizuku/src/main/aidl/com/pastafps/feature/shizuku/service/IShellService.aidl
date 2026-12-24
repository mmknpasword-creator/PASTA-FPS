package com.pastafps.feature.shizuku.service;

import android.os.Bundle;

// Runs ONE allowlisted command inside the process that Shizuku starts for this service.
// The service re-checks the allowlist itself; it never executes a command it does not recognize.
// Reply keys are defined in ShellProtocol (Kotlin).
interface IShellService {
    Bundle run(in String[] argv, int maxOutputBytes, long timeoutMs) = 1;

    // Called by Shizuku when the service is unbound with removal. Shizuku's convention is code 16777114.
    void destroy() = 16777114;
}
