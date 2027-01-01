package ink.stroh.stfuok.adapter.updater

import java.nio.file.Files
import java.nio.file.Path

/**
 * What this installation can do with a release (DEC Q125, Q131, J3): its OS and architecture as asset names use them,
 * whether it runs from the packaged launcher, and on Linux the package type that fits the system.
 */
data class UpdatePlatform(val os: String, val arch: String, val packaged: Boolean, val linuxPackage: String?) {

    /** The asset of [version] for this platform: stfu-ok-<version>-<os>-<arch>.<ext>; null where there is none. */
    fun assetName(version: String): String? {
        val extension = when (os) {
            "windows" -> "msi"
            "macos" -> "zip"
            "linux" -> linuxPackage ?: return null
            else -> return null
        }
        return "stfu-ok-$version-$os-$arch.$extension"
    }

    companion object {
        /** This JVM: jpackage's launcher sets jpackage.app-path; Linux reads /etc/os-release. */
        fun current(): UpdatePlatform {
            val osRelease = Path.of("/etc/os-release").takeIf(Files::isReadable)?.let(Files::readString)
            return of(System.getProperty("os.name"), System.getProperty("os.arch"), System.getProperty("jpackage.app-path"), osRelease)
        }

        fun of(osName: String, osArch: String, appPath: String?, osRelease: String?): UpdatePlatform {
            val name = osName.lowercase()
            val os = when {
                name.startsWith("windows") -> "windows"
                name.startsWith("mac") -> "macos"
                name.startsWith("linux") -> "linux"
                else -> "other"
            }
            val arch = when (osArch.lowercase()) {
                "aarch64", "arm64" -> "aarch64"
                else -> "x64"
            }
            return UpdatePlatform(os, arch, appPath != null, if (os == "linux") packageType(osRelease) else null)
        }

        private fun packageType(osRelease: String?): String? {
            val ids = osRelease.orEmpty().lines()
                .filter { it.startsWith("ID=") || it.startsWith("ID_LIKE=") }
                .flatMap { it.substringAfter('=').trim('"').split(' ') }
            return when {
                ids.any { it in DEB } -> "deb"
                ids.any { it in RPM } -> "rpm"
                else -> null
            }
        }

        private val DEB = setOf("debian", "ubuntu")
        private val RPM = setOf("fedora", "rhel", "centos", "suse", "opensuse")
    }
}
