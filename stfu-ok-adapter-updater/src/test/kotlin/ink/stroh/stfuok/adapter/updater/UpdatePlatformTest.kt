package ink.stroh.stfuok.adapter.updater

import kotlin.test.Test
import kotlin.test.assertEquals

/** What this installation can do with a release (DEC Q125, Q131, J3). */
class UpdatePlatformTest {
    private fun platform(os: String, arch: String = "amd64", appPath: String? = "/opt/stfu-ok/bin/stfu-ok", osRelease: String? = null) =
        UpdatePlatform.of(os, arch, appPath, osRelease)

    @Test
    fun theOsAndTheArchitectureGetTheirAssetNames() {
        assertEquals(
            listOf("windows x64", "macos aarch64", "linux x64", "macos x64", "other aarch64"),
            listOf(platform("Windows 11"), platform("Mac OS X", "aarch64"), platform("Linux"), platform("Mac OS X", "x86_64"), platform("FreeBSD", "arm64"))
                .map { "${it.os} ${it.arch}" },
        )
    }

    /** DEC J3: only the packaged launcher sets jpackage.app-path. */
    @Test
    fun withoutTheLauncherPathItIsNotPackaged() {
        assertEquals(listOf(true, false), listOf(platform("Windows 11").packaged, platform("Windows 11", appPath = null).packaged))
    }

    /** DEC Q131: deb for Debian and its family, rpm for the Red Hat and SUSE families, from /etc/os-release. */
    @Test
    fun linuxGetsItsPackageTypeFromOsRelease() {
        val packages = listOf(
            "ID=ubuntu\nID_LIKE=debian", "ID=debian", "ID=linuxmint\nID_LIKE=\"ubuntu debian\"", "ID=fedora",
            "ID=\"opensuse-tumbleweed\"\nID_LIKE=\"opensuse suse\"", "ID=rocky\nID_LIKE=\"rhel centos fedora\"", "ID=arch", null,
        ).map { platform("Linux", osRelease = it).linuxPackage }

        assertEquals(listOf("deb", "deb", "deb", "rpm", "rpm", "rpm", null, null), packages)
    }

    @Test
    fun theAssetNameHasVersionOsAndArchitecture() {
        assertEquals("stfu-ok-1.2.0-windows-x64.msi", platform("Windows 11").assetName("1.2.0"))
        assertEquals("stfu-ok-1.2.0-macos-aarch64.zip", platform("Mac OS X", "aarch64").assetName("1.2.0"))
        assertEquals("stfu-ok-1.2.0-linux-x64.rpm", platform("Linux", osRelease = "ID=fedora").assetName("1.2.0"))
        assertEquals(null, platform("Linux", osRelease = "ID=arch").assetName("1.2.0"))
    }
}
