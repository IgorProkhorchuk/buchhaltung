package org.ichderbuchhalter.theory

import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.Context
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response

@Path("/courses/{track}/lessons/{lesson}/theory")
class TheoryResource(private val pages: TheoryPages, private val rendering: TheoryResponses) {
    @GET
    @Produces(MediaType.TEXT_HTML)
    fun get(
        @PathParam("track") track: String,
        @PathParam("lesson") lesson: String,
        @QueryParam("lang") language: String?,
        @Context headers: HttpHeaders,
    ): Response = rendering.render(pages.find(track, lesson, language, headers.acceptableLanguages.map { it.language }))
}
