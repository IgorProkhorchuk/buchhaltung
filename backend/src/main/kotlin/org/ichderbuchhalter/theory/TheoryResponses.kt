package org.ichderbuchhalter.theory

import io.quarkus.qute.Location
import io.quarkus.qute.Template
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.NotFoundException
import jakarta.ws.rs.core.Response
import java.net.URI

@ApplicationScoped
class TheoryResponses(@Location("theory") private val template: Template) {
    fun render(view: TheoryView?): Response = when (view) {
        null -> throw NotFoundException()
        is ChooseTheoryLanguage -> Response.seeOther(URI.create(view.url)).build()
        is TheoryPage -> Response.ok(template.data("page", view).setLocale(view.language))
            .header("Cache-Control", "no-store")
            .build()
    }
}
