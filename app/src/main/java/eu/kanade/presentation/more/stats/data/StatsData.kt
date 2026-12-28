package eu.kanade.presentation.more.stats.data

import tachiyomi.domain.manga.model.MangaCover

sealed interface StatsData {

    data class Overview(
        val libraryMangaCount: Int,
        val completedMangaCount: Int,
        val totalReadDuration: Long,
    ) : StatsData

    data class Titles(
        val globalUpdateItemCount: Int,
        val startedMangaCount: Int,
        val localMangaCount: Int,
    ) : StatsData

    data class Chapters(
        val totalChapterCount: Int,
        val readChapterCount: Int,
        val downloadCount: Int,
    ) : StatsData

    data class Trackers(
        val trackedTitleCount: Int,
        val meanScore: Double,
        val trackerCount: Int,
    ) : StatsData

    // KMK -->
    data class Reading(
        val totalDurationMs: Long,
        val activeDays: Int,
        val sessions: Int,
        val works: Int,
        val streakDays: Int,
        val daily: List<DayStat>,
        val hourlyCounts: List<Int>,
        val topMangas: List<TopManga>,
    ) : StatsData

    data class DayStat(
        val dateEpochDay: Long,
        val durationMs: Long,
        val sessions: Int,
    )

    data class TopManga(
        val title: String,
        val coverData: MangaCover,
        val durationMs: Long,
        val chaptersRead: Int,
    )
    // KMK <--
}
