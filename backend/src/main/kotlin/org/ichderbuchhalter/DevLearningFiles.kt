package org.ichderbuchhalter

import io.quarkus.arc.profile.IfBuildProfile
import io.vertx.ext.web.Router
import io.vertx.ext.web.handler.FileSystemAccess
import io.vertx.ext.web.handler.StaticHandler
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import java.nio.file.Path

@IfBuildProfile("dev")
@ApplicationScoped
class DevLearningFiles {
    fun register(@Observes router: Router) {
        val root = Path.of("build/generated/learning-site").toAbsolutePath()
        listOf("courses", "preview").forEach { prefix ->
            router.route("/$prefix/*").order(-1).handler(
                StaticHandler.create(FileSystemAccess.ROOT, root.resolve(prefix).toString())
                    .setCachingEnabled(false).setIndexPage("index.html").setIncludeHidden(false),
            )
        }
    }
}
