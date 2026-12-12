package com.awasigogera.voicecalculator.data

import com.awasigogera.voicecalculator.domain.*
import com.awasigogera.voicecalculator.voice.ReviewRow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Workspace(val draft: Draft, val pending: List<ReviewRow>, val input: String,
                     val started: Long, val favorites: List<Item> = emptyList(), val shop: String = "",
                     val calculationIds: Set<String> = emptySet(), val calculatedText: String = "") {
    fun encode() = Json.encodeToString(this)
}
