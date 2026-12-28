package nl.fidyo.app.engine

import java.io.File
import nl.fidyo.app.core.AudioTags

/** Zet titel, artiest en hoes in een mp3; het geluid zelf verandert niet. */
class AudioTagger(private val ffmpeg: FfmpegRunner) {
    fun tag(file: File, tags: AudioTags): File {
        val cover = tags.cover?.takeIf { it.isNotEmpty() }?.let(::File)?.takeIf { it.isFile }
        return ffmpeg.replace(file, "gegevens", arguments(file, cover, tags)) {}
    }

    private fun arguments(input: File, cover: File?, tags: AudioTags): List<String> = buildList {
        addAll(listOf("-i", input.path))
        if (cover != null) addAll(listOf("-i", cover.path))
        addAll(listOf("-map", "0:a"))
        when {
            cover != null -> addAll(listOf("-map", "1:v"))
            // Zonder eigen keuze blijft het beeld van de video staan.
            tags.cover == null -> addAll(listOf("-map", "0:v?"))
        }
        addAll(listOf("-c", "copy", "-id3v2_version", "3"))
        if (tags.cover != "") {
            addAll(listOf("-metadata:s:v", "title=Album cover", "-metadata:s:v", "comment=Cover (front)", "-disposition:v", "attached_pic"))
        }
        addAll(listOf("-metadata", "title=${tags.title}", "-metadata", "artist=${tags.artist}"))
    }
}
