package com.kurs.epubreader.data.epub

import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Extracts an EPUB (ZIP) into [destDir] preserving internal paths (META-INF, OEBPS, …).
 * Guards against zip-slip paths.
 */
object EpubUnpacker {

    fun unpack(inputStream: InputStream, destDir: File): Boolean = runCatching {
        destDir.mkdirs()
        val destRoot = destDir.canonicalFile
        val destPrefix = destRoot.absolutePath + File.separator

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val entryName = entry.name.replace('\\', '/').trimStart('/')
                if (entry.isDirectory || entryName.isBlank()) {
                    zip.closeEntry()
                    entry = zip.nextEntry
                    continue
                }
                val outFile = File(destDir, entryName)
                outFile.parentFile?.mkdirs()
                val outCanon = outFile.canonicalFile
                if (!outCanon.absolutePath.startsWith(destPrefix)) {
                    zip.closeEntry()
                    entry = zip.nextEntry
                    continue
                }
                outFile.outputStream().use { output -> zip.copyTo(output) }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        true
    }.getOrDefault(false)
}
