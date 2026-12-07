package com.prism.music

import com.prism.music.data.innertube.Parser
import com.prism.music.data.model.HomeChip
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Home's mood chips (Energize, Workout…), from the shape a signed-out FEmusic_home had on 2026-12-07: the section list's
 * header holds a chip cloud, each chip leading back to Home with its own params.
 */
class HomeChipsTest {
    private fun chip(text: String, browseId: String, params: String?) = """
        {"chipCloudChipRenderer":{"text":{"runs":[{"text":"$text"}]},
         "navigationEndpoint":{"browseEndpoint":{"browseId":"$browseId"${if (params != null) ""","params":"$params"""" else ""}}}}}
    """

    private val home = Json.parseToJsonElement("""
        {"contents":{"singleColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":{
          "header":{"chipCloudRenderer":{"chips":[
            ${chip("Podcasts", "FEmusic_home", "ggNCSgQIDBAD")},
            ${chip("Energize", "FEmusic_home", "ggNCSgQIDBAB")},
            ${chip("Energize", "FEmusic_home", "ggNCSgQIDBAB")},
            ${chip("Charts", "FEmusic_charts", "xyz")},
            ${chip("Relax", "FEmusic_home", null)}
          ]}},
          "contents":[]}}}}]}}}
    """)

    @Test fun chipsThatLeadBackToHomeAreKeptInOrder() {
        assertEquals(listOf(HomeChip("Podcasts", "ggNCSgQIDBAD"), HomeChip("Energize", "ggNCSgQIDBAB")), Parser.homeChips(home))
    }

    @Test fun noChipCloudIsNoChips() {
        assertEquals(emptyList<HomeChip>(), Parser.homeChips(Json.parseToJsonElement("""{"contents":{}}""")))
    }
}
