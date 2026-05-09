package studio.pocket.echoword.data.importer

import java.io.File

class ImportAudioStorage(
    private val rootDir: File,
) {
    fun saveAudioFiles(
        importId: String,
        audioFiles: Map<String, ByteArray>,
    ): Map<String, String> {
        val audioDir = rootDir
            .resolve("imports")
            .resolve(importId)
            .resolve("audio")
        require(audioDir.mkdirs() || audioDir.isDirectory) { "Unable to create import audio directory: $audioDir" }

        return audioFiles.mapValues { (entryName, bytes) ->
            val path = ZipEntryNameValidator.classify(entryName)
            require(path is ZipEntryPath.AudioFile) { "Invalid audio entry: $entryName" }
            val filename = entryName.substringAfter("audio/")
            val destination = audioDir.resolve(filename)
            destination.writeBytes(bytes)
            destination.absolutePath
        }
    }
}
