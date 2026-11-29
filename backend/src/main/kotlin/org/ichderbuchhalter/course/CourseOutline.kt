package org.ichderbuchhalter.course

import kotlinx.serialization.Serializable

@Serializable
data class CourseOutline(
    val track: String,
    val languages: List<String>,
    val title: Map<String, String>,
    val description: Map<String, String>,
    val modules: List<OutlineModule>,
)

@Serializable
data class OutlineModule(
    val id: String,
    val level: Int,
    val prerequisites: List<String>,
    val translations: Map<String, ModuleTranslation>,
)

@Serializable
data class ModuleTranslation(val title: String, val summary: String, val topics: List<String>)
