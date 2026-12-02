package org.ichderbuchhalter.content

import io.quarkus.qute.Engine
import io.quarkus.qute.HtmlEscaper
import io.quarkus.qute.NamespaceResolver
import io.quarkus.qute.ReflectionValueResolver
import io.quarkus.qute.Variant
import java.util.Properties
import java.util.concurrent.CompletableFuture

class PageTemplates {
    private val engines = languageNames.keys.associateWith { language ->
        val builder = Engine.builder().addDefaults().addValueResolver(ReflectionValueResolver())
            .addResultMapper(HtmlEscaper(listOf("text/html")))
        listOf("course", "theory", "practice").forEach { namespace ->
            val messages = Properties()
            val resource = checkNotNull(javaClass.getResourceAsStream("/messages/${namespace}_$language.properties"))
            resource.reader(Charsets.UTF_8).use { messages.load(it) }
            builder.addNamespaceResolver(NamespaceResolver.builder(namespace).resolveAsync { context ->
                val text = checkNotNull(messages.getProperty(context.name)) { "Unknown message: $namespace:${context.name}" }
                if (context.params.isEmpty()) CompletableFuture.completedFuture<Any>(text)
                else context.evaluate(context.params.single()).thenApply<Any> { value ->
                    text.replace("{number}", value.toString()).replace("{count}", value.toString())
                }
            }.build())
        }
        builder.build()
    }

    fun render(name: String, language: String, page: Map<String, Any?>): String {
        val source = checkNotNull(javaClass.getResource("/templates/$name.qute.html")).readText()
        return engines.getValue(language).parse(source, Variant.forContentType("text/html"), "$name.html")
            .data("page", page).render()
    }
}
