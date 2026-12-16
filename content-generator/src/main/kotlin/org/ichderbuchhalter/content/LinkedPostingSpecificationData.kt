package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

/** Composes validated posting specifications without changing their row or scoring rules. */
internal class LinkedPostingSpecificationData(private val postings: PostingSpecificationData) {
    fun from(data: Map<String, Any?>): JsonObject {
        val chronology = data.text("chronology")
        require(chronology in setOf("fixed", "unordered")) { "chronology: потрібне fixed або unordered" }
        val followThrough = data.text("follow_through")
        require(followThrough in setOf("none", "submitted_dependencies")) {
            "follow_through: потрібне none або submitted_dependencies"
        }
        val steps = data.items("steps")
        require(steps.size >= 2) { "steps: потрібні щонайменше два кроки" }
        val ids = mutableSetOf<String>()
        val previousPostings = linkedMapOf<String, JsonObject>()
        val specifications = steps.mapIndexed { index, value ->
            val step = mapping(value)
            val id = step.text("id")
            require(ids.add(id)) { "steps: повторний id «$id»" }
            try {
                require(step["posting"] is Map<*, *>) { "posting: потрібен опис проведення" }
                val posting = postings.from(mapping(step["posting"]))
                val specification = buildJsonObject {
                    put("id", id)
                    put("posting", posting)
                    if ("dependencies" in step) {
                        put("dependencies", LinkedPostingDependenciesData(previousPostings).from(step, posting))
                    }
                }
                previousPostings[id] = posting
                specification
            } catch (error: Exception) {
                throw IllegalArgumentException("steps[${index + 1}] «$id»: ${error.message}", error)
            }
        }
        return buildJsonObject {
            put("chronology", chronology)
            put("follow_through", followThrough)
            put("steps", JsonArray(specifications))
            putJsonObject("scoring") { put("policy", "sum_children") }
        }
    }
}
