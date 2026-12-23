package eu.kanade.domain.source.service

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SourceOrderTest {

    @Test
    fun `decodes ids and ignores invalid entries`() {
        SourceOrder.decode("3, 1,,x,2") shouldBe listOf(3L, 1L, 2L)
    }

    @Test
    fun `encoding and decoding round trips`() {
        SourceOrder.decode(SourceOrder.encode(listOf(5L, 2L, 9L))) shouldBe listOf(5L, 2L, 9L)
    }

    @Test
    fun `orders listed sources and keeps the rest stable at the end`() {
        val sources = listOf(10L, 20L, 30L, 40L)
        SourceOrder.apply(sources, "30,10") { it } shouldBe listOf(30L, 10L, 20L, 40L)
    }

    @Test
    fun `an empty order leaves the list unchanged`() {
        val sources = listOf(10L, 20L)
        SourceOrder.apply(sources, "") { it } shouldBe sources
    }

    @Test
    fun `index map reflects the saved order`() {
        SourceOrder.indexMap("7,3") shouldBe mapOf(7L to 0, 3L to 1)
    }
}
