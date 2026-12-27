package eu.kanade.presentation.manga.components

import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.manga.ChapterList
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import tachiyomi.domain.chapter.model.Chapter

class GroupedChapterListTest {

    private fun item(id: Long, mangaId: Long, number: Double) = ChapterList.Item(
        chapter = Chapter.create().copy(id = id, mangaId = mangaId, chapterNumber = number, url = "/$id"),
        downloadState = Download.State.NOT_DOWNLOADED,
        downloadProgress = 0,
        sourceName = "Source$mangaId",
        showScanlator = false,
    )

    @Test
    fun `groups same chapter number across sources`() {
        val rows = buildGroupedChapterRows(
            listOf(
                item(1, 10, 1.0),
                item(2, 20, 1.0),
                item(3, 10, 2.0),
                item(4, 20, 2.0),
                item(5, 30, 2.0),
            ),
        )
        rows.size shouldBe 2
        val first = rows[0].shouldBeInstanceOf<GroupedChapterRow.Group>()
        first.number shouldBe 1.0
        first.entries.map { it.chapter.id } shouldBe listOf(1L, 2L)
        val second = rows[1].shouldBeInstanceOf<GroupedChapterRow.Group>()
        second.entries.size shouldBe 3
    }

    @Test
    fun `unrecognized numbers stay in their own groups`() {
        val rows = buildGroupedChapterRows(
            listOf(
                item(1, 10, -1.0),
                item(2, 20, -1.0),
                item(3, 10, 1.0),
            ),
        )
        rows.size shouldBe 3
        rows.filterIsInstance<GroupedChapterRow.Group>().forEach { group ->
            group.entries.size shouldBe 1
        }
    }

    @Test
    fun `missing count rows keep their position`() {
        val rows = buildGroupedChapterRows(
            listOf(
                item(1, 10, 1.0),
                ChapterList.MissingCount(id = "m1", count = 2),
                item(2, 10, 4.0),
                item(3, 20, 4.0),
            ),
        )
        rows.size shouldBe 3
        rows[1].shouldBeInstanceOf<GroupedChapterRow.Missing>()
        (rows[1] as GroupedChapterRow.Missing).count shouldBe 2
    }

    @Test
    fun `preferred entry follows chapter priority`() {
        val group = GroupedChapterRow.Group(
            key = "group-1.0",
            number = 1.0,
            entries = listOf(item(1, 10, 1.0), item(2, 20, 1.0), item(3, 30, 1.0)),
        )
        preferredEntry(group, mapOf(30L to 0, 10L to 1, 20L to 2)).chapter.id shouldBe 3L
        // Unknown manga ids fall back to list order via MAX_VALUE priority.
        preferredEntry(group, emptyMap()).chapter.id shouldBe 1L
    }

    @Test
    fun `800 chapters from many sources group without losing entries`() {
        val items = (1..800).flatMap { chapter ->
            (1..5).map { source ->
                item(
                    id = chapter * 10L + source,
                    mangaId = source * 100L,
                    number = chapter.toDouble(),
                )
            }
        }
        // Plus unrecognized extras interleaved.
        val withExtras = items.toMutableList().apply {
            add(0, item(999_001, 10, -1.0))
            add(item(999_002, 20, -1.0))
        }

        val rows = buildGroupedChapterRows(withExtras)

        val groups = rows.filterIsInstance<GroupedChapterRow.Group>()
        groups.size shouldBe 802
        groups.sumOf { it.entries.size } shouldBe withExtras.size
        groups.first { it.number == 512.0 }.entries.size shouldBe 5
    }
}
