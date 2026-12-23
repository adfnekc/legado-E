package io.legado.app.help

import android.graphics.Bitmap
import android.support.v4.media.MediaMetadataCompat
import io.legado.app.help.config.AppConfig

/**
 * 车机蓝牙(AVRCP)显示字段的来源。
 *
 * 手机通过蓝牙把媒体信息发给车机时, Android 蓝牙栈只会读取 MediaSession 里的这几个键
 * (见 AOSP packages/modules/Bluetooth .../audio_util/helpers/Metadata.java):
 *   TITLE / ARTIST / ALBUM / GENRE / TRACK_NUMBER / NUM_TRACKS / DURATION / 封面
 * AVRCP 协议没有歌词通道, 所以"当前段落"只能占用其中一个文本槽位,
 * 这也是音乐播放器在车机上显示不出歌词的原因。
 */
enum class BtMetadataField(val value: String) {
    NONE("none"),
    BOOK_NAME("bookName"),
    CHAPTER_NAME("chapterName"),
    PARAGRAPH("paragraph"),
    AUTHOR("author"),
    PARAGRAPH_PROGRESS("paragraphProgress"),
    CHAPTER_PROGRESS("chapterProgress");

    companion object {
        fun fromValue(value: String?): BtMetadataField =
            entries.firstOrNull { it.value == value } ?: NONE
    }
}

/**
 * 拼装元数据所需的原始数据
 */
data class BtMetadataSource(
    val bookName: String,
    val chapterName: String,
    val author: String,
    val paragraph: String,
    /** 从 0 开始 */
    val paragraphIndex: Int,
    val paragraphCount: Int,
    /** 从 0 开始 */
    val chapterIndex: Int,
    val chapterCount: Int,
)

/**
 * 已解析出来的字段值, 用于和上一次推送做比较去重
 */
data class BtMetadataFields(
    val title: String?,
    val artist: String?,
    val album: String?,
    val genre: String?,
    val trackNumber: Long,
    val numTracks: Long,
) {
    fun toMediaMetadata(cover: Bitmap?): MediaMetadataCompat {
        val builder = MediaMetadataCompat.Builder()
        cover?.let { builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, it) }
        title?.let { builder.putText(MediaMetadataCompat.METADATA_KEY_TITLE, it) }
        artist?.let { builder.putText(MediaMetadataCompat.METADATA_KEY_ARTIST, it) }
        album?.let { builder.putText(MediaMetadataCompat.METADATA_KEY_ALBUM, it) }
        genre?.let { builder.putText(MediaMetadataCompat.METADATA_KEY_GENRE, it) }
        builder.putLong(MediaMetadataCompat.METADATA_KEY_TRACK_NUMBER, trackNumber)
        builder.putLong(MediaMetadataCompat.METADATA_KEY_NUM_TRACKS, numTracks)
        // Android Auto / 部分车机的 "浏览" 列表读的是 DISPLAY_* 字段
        title?.let { builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, it) }
        artist?.let { builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, it) }
        album?.let { builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, it) }
        return builder.build()
    }
}

object ReadAloudBtMetadata {

    private const val ELLIPSIS = "…"

    /**
     * 按用户配置把书名/章节名/当前段落等映射到车机能显示的槽位
     */
    fun resolve(source: BtMetadataSource): BtMetadataFields {
        val maxLength = AppConfig.readAloudBtTextLength
        val fields = mapOf(
            BtMetadataField.BOOK_NAME to source.bookName,
            BtMetadataField.CHAPTER_NAME to source.chapterName,
            BtMetadataField.PARAGRAPH to source.paragraph,
            BtMetadataField.AUTHOR to source.author,
        )
        fun textOf(field: BtMetadataField): String? {
            val raw = fields[field] ?: return null
            return truncate(raw, maxLength)
        }

        val title = textOf(AppConfig.readAloudBtTitle)
            ?: truncate(source.chapterName, maxLength)
            ?: truncate(source.bookName, maxLength)
        val artist = textOf(AppConfig.readAloudBtArtist)
        val album = textOf(AppConfig.readAloudBtAlbum)
        val genre = textOf(AppConfig.readAloudBtGenre)
        val (trackNumber, numTracks) = when (AppConfig.readAloudBtTrack) {
            BtMetadataField.CHAPTER_PROGRESS ->
                (source.chapterIndex + 1).toLong() to source.chapterCount.toLong()

            BtMetadataField.PARAGRAPH_PROGRESS ->
                (source.paragraphIndex + 1).toLong() to source.paragraphCount.toLong()

            else -> 0L to 0L
        }
        return BtMetadataFields(title, artist, album, genre, trackNumber, numTracks)
    }

    private fun truncate(text: String?, maxLength: Int): String? {
        if (text.isNullOrBlank()) return null
        // 车机一般只显示一两行, 换行和连续空白先压平
        val oneLine = text.replace(WHITESPACE, " ").trim()
        if (oneLine.isEmpty()) return null
        if (maxLength <= 0 || oneLine.length <= maxLength) return oneLine
        return oneLine.take(maxLength) + ELLIPSIS
    }

    private val WHITESPACE = Regex("\\s+")
}
