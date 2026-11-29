package org.ichderbuchhalter.practice

import io.quarkus.arc.profile.IfBuildProfile
import io.quarkus.qute.Location
import io.quarkus.qute.Template
import jakarta.enterprise.context.ApplicationScoped
import jakarta.ws.rs.*
import jakarta.ws.rs.core.Context
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.net.URI

@Path("/courses/{track}/lessons/{lesson}/practice")
class PracticeResource(private val pages: PracticePages, private val responses: PracticeResponses) {
    @GET
    @Produces(MediaType.TEXT_HTML)
    fun get(
        @PathParam("track") track: String,
        @PathParam("lesson") lesson: String,
        @QueryParam("lang") language: String?,
        @Context headers: HttpHeaders,
    ): Response = responses.render(pages.find(track, lesson, language, headers.acceptableLanguages.map { it.language }))
}

@IfBuildProfile("dev")
@Path("/preview/courses/{track}/lessons/{lesson}/practice")
class DraftPracticeResource(private val pages: PracticePages, private val responses: PracticeResponses) {
    @GET
    @Produces(MediaType.TEXT_HTML)
    fun get(
        @PathParam("track") track: String,
        @PathParam("lesson") lesson: String,
        @QueryParam("lang") language: String?,
        @Context headers: HttpHeaders,
    ): Response = responses.render(
        pages.find(track, lesson, language, headers.acceptableLanguages.map { it.language }, preview = true),
    )
}

@ApplicationScoped
class PracticeResponses(@Location("practice") private val template: Template) {
    fun render(view: PracticeView?): Response = when (view) {
        null -> throw NotFoundException()
        is PracticeLanguageChoice -> Response.seeOther(URI.create(view.url)).build()
        is PracticePage -> Response.ok(template.data("page", view).setLocale(view.language))
            .header("Cache-Control", "no-store").build()
    }
}
