package com.pastafps.feature.shizuku.domain

/** The identity a Shizuku service runs as. ADB and Root are different things and are never merged. */
enum class ShizukuIdentity {
    /** UID 2000: the adb shell. Started through Wireless Debugging or USB ADB. This is NOT root. */
    ADB_SHELL,

    /** UID 0: root. Only when Shizuku was started by a rooted device. */
    ROOT,

    /** Any other UID. Treated as unverified, so no operation runs. */
    OTHER_UID,

    /** The UID could not be read. */
    UNKNOWN,
}

const val ADB_SHELL_UID = 2000
const val ROOT_UID = 0

fun classifyUid(uid: Int?): ShizukuIdentity = when (uid) {
    null -> ShizukuIdentity.UNKNOWN
    ADB_SHELL_UID -> ShizukuIdentity.ADB_SHELL
    ROOT_UID -> ShizukuIdentity.ROOT
    else -> ShizukuIdentity.OTHER_UID
}

/** Reads the uid from the output of the `id` command, for example "uid=2000(shell) gid=2000(shell)". */
fun parseUidFromIdOutput(output: String): Int? =
    Regex("""uid=(\d+)""").find(output)?.groupValues?.get(1)?.toIntOrNull()
