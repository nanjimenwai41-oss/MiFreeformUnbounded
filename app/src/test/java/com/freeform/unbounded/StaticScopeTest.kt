package com.freeform.unbounded

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaticScopeTest {
    @Test fun allStaticPackagesAndTheirChildProcessesAreRecognized() {
        RestartScopes.allStatic.forEach { target ->
            assertTrue(RestartScopes.containsProcess(target.packageName))
            assertTrue(RestartScopes.containsProcess("${target.packageName}:wallpaper"))
        }
    }

    @Test fun similarPackageNamesCannotCountAsActiveStaticTargets() {
        listOf(
            "",
            "systemui",
            "com.android.systemui.fake",
            "com.miui.aod.fake",
            "com.miui.miwallpaper.unknown",
            "com.miui.miwallpaper.snowmountain.fake:wallpaper",
            "example.com.miui.miwallpaper",
            "io.github.nanjimenwai41_oss.mifreeformunbounded",
        ).forEach { assertFalse(it, RestartScopes.containsProcess(it)) }
    }
}
