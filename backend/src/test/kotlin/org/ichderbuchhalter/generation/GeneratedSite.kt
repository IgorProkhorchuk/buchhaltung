package org.ichderbuchhalter.generation

import io.restassured.path.xml.XmlPath
import org.assertj.core.api.Assertions.assertThat

internal object GeneratedSite {
    // The build must generate these resources from src/test/fixtures/learning-site.
    // There are deliberately no hand-written HTML files for this synthetic course.
    fun resource(path: String) = javaClass.getResource("/META-INF/resources$path")

    fun source(path: String): String {
        val resource = resource(path)
        assertThat(resource).describedAs("Generated learning artifact: $path").isNotNull()
        return checkNotNull(resource).readText(Charsets.UTF_8)
    }

    fun html(path: String): XmlPath = XmlPath(XmlPath.CompatibilityMode.HTML, source(path))

    fun links(page: XmlPath): List<String> = page.getList("**.findAll { it.name() == 'a' }.@href")
}
