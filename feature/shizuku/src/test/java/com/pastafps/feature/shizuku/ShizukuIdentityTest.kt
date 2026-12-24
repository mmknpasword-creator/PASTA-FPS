package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.ShizukuIdentity
import com.pastafps.feature.shizuku.domain.classifyUid
import com.pastafps.feature.shizuku.domain.parseUidFromIdOutput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** NOT RUN: no compiler available. */
class ShizukuIdentityTest {
    @Test
    fun uid_2000_is_adb_shell_and_never_root() {
        assertEquals(ShizukuIdentity.ADB_SHELL, classifyUid(2000))
    }

    @Test
    fun uid_0_is_root() {
        assertEquals(ShizukuIdentity.ROOT, classifyUid(0))
    }

    @Test
    fun other_uids_are_unverified_and_missing_uid_is_unknown() {
        assertEquals(ShizukuIdentity.OTHER_UID, classifyUid(10123))
        assertEquals(ShizukuIdentity.UNKNOWN, classifyUid(null))
    }

    @Test
    fun uid_is_parsed_from_id_output() {
        assertEquals(2000, parseUidFromIdOutput("uid=2000(shell) gid=2000(shell) groups=2000(shell)"))
        assertEquals(0, parseUidFromIdOutput("uid=0(root) gid=0(root)"))
    }

    @Test
    fun unparseable_id_output_gives_no_uid() {
        assertNull(parseUidFromIdOutput("permission denied"))
        assertNull(parseUidFromIdOutput(""))
    }
}
