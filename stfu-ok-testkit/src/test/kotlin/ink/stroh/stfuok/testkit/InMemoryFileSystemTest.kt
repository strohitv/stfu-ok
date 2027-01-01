package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.FileSystemPort

class InMemoryFileSystemTest : FileSystemPortContract() {
    override fun createFileSystem(tree: Tree): Pair<FileSystemPort, String> {
        val fs = InMemoryFileSystem()
        val root = "/root"
        fs.directory(root)
        tree.directories.forEach { fs.directory("$root/$it") }
        tree.hiddenDirectories.forEach { fs.directory("$root/$it", hidden = true) }
        tree.files.forEach { (path, size) -> fs.file("$root/$path", size) }
        tree.unreadableDirectories.forEach { fs.unreadable("$root/$it") }
        tree.lockedFiles.forEach { fs.locked("$root/$it") }
        return fs to root
    }
}
