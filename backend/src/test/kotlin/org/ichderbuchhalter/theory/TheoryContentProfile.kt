package org.ichderbuchhalter.theory

import io.quarkus.test.junit.QuarkusTestProfile
import java.nio.file.Path

class TheoryContentProfile : QuarkusTestProfile {
    override fun getConfigOverrides(): Map<String, String> {
        val content = checkNotNull(javaClass.getResource("/theory-content"))
        return mapOf("learning.content-root" to Path.of(content.toURI()).toString())
    }
}
