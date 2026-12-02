package org.ichderbuchhalter

import io.quarkus.arc.profile.IfBuildProfile
import jakarta.ws.rs.GET
import jakarta.ws.rs.NotFoundException
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.Context
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.Response
import java.net.URI

@Path("/courses/{track}")
class LearningRedirects {
    @GET
    fun contents(
        @PathParam("track") track: String, @QueryParam("lang") language: String?, @Context headers: HttpHeaders,
    ): Response = redirect(track, language, headers, "contents")

    @GET
    @Path("/lessons/{lesson}/{kind}")
    fun lesson(
        @PathParam("track") track: String, @PathParam("lesson") lesson: String,
        @PathParam("kind") kind: String, @QueryParam("lang") language: String?, @Context headers: HttpHeaders,
    ): Response {
        if (kind !in setOf("theory", "practice") || !lesson.matches(Regex("[a-z0-9]+(?:-[a-z0-9]+)*")))
            throw NotFoundException()
        return redirect(track, language, headers, "$lesson/$kind")
    }
}

@IfBuildProfile("dev")
@Path("/preview/courses/{track}/lessons/{lesson}/{kind}")
class PreviewLearningRedirects {
    @GET
    fun lesson(
        @PathParam("track") track: String, @PathParam("lesson") lesson: String,
        @PathParam("kind") kind: String, @QueryParam("lang") language: String?, @Context headers: HttpHeaders,
    ): Response {
        if (kind !in setOf("theory", "practice") || !lesson.matches(Regex("[a-z0-9]+(?:-[a-z0-9]+)*")))
            throw NotFoundException()
        return redirect(track, language, headers, "$lesson/$kind", "/preview")
    }
}

private fun redirect(track: String, requested: String?, headers: HttpHeaders, suffix: String, prefix: String = ""): Response {
    if (track !in setOf("de", "ua")) throw NotFoundException()
    val known = setOf("uk", "de", "en")
    val language = requested?.takeIf { it in known }
        ?: headers.acceptableLanguages.firstOrNull { it.language in known }?.language ?: "uk"
    val target = if (track == "de" && language == "en") "contents" else suffix
    return Response.seeOther(URI.create("$prefix/courses/$track/$language/$target/")).build()
}
