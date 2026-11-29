package org.ichderbuchhalter.course

import io.quarkus.qute.Location
import io.quarkus.qute.Template
import io.quarkus.qute.TemplateInstance
import jakarta.ws.rs.GET
import jakarta.ws.rs.NotFoundException
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.Context
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType

@Path("/courses/{track}")
class CourseResource(
    private val pages: CoursePages,
    @Location("course") private val template: Template,
) {
    @GET
    @Produces(MediaType.TEXT_HTML)
    fun get(
        @PathParam("track") track: String,
        @QueryParam("lang") language: String?,
        @Context headers: HttpHeaders,
    ): TemplateInstance {
        val page = pages.find(track, language, headers.acceptableLanguages.map { it.language })
            ?: throw NotFoundException()
        return template.data("page", page).setLocale(page.language)
    }
}
