/*
 * Copyright 2026 Cyface GmbH
 *
 * This file is part of the Cyface Data Collector.
 *
 * The Cyface Data Collector is free software: you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * The Cyface Data Collector is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with the Cyface Data Collector. If not, see
 * <http://www.gnu.org/licenses/>.
 */
package de.cyface.collector

import io.vertx.core.Vertx
import io.vertx.core.VertxOptions
import io.vertx.core.json.JsonObject
import io.vertx.micrometer.MicrometerMetricsOptions
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import java.io.IOException
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import java.util.concurrent.TimeUnit

/**
 * Starts Vert.x the way [Application] does with `metrics.enabled`.
 *
 * Vert.x 4 needs the Prometheus registry of Micrometer 1.12. A newer
 * Micrometer lets the collector fail at startup with a
 * `NoClassDefFoundError`, which no other test notices.
 */
class ApplicationMetricsTest {

    @Test
    fun `Enabled metrics serve the Prometheus endpoint`() {
        val oocut = Application()
        oocut.afterConfigParsed(JsonObject().put("metrics.enabled", true))
        val options = VertxOptions()
        oocut.beforeStartingVertx(options)
        // The default port 8081 might be in use on the machine of the test.
        val port = freePort()
        val metricsOptions = options.metricsOptions as MicrometerMetricsOptions
        metricsOptions.prometheusOptions.embeddedServerOptions.port = port

        val vertx = Vertx.vertx(options)
        try {
            oocut.afterStartingVertx(vertx)

            val response = scrape(port)

            assertThat(response.statusCode(), equalTo(HTTP_OK))
            assertThat(response.body(), containsString("jvm_memory_used_bytes"))
        } finally {
            vertx.close().toCompletionStage().toCompletableFuture()
                .get(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        }
    }

    private fun freePort() = ServerSocket(0).use { it.localPort }

    /**
     * Requests the metrics. Vert.x starts the embedded server
     * asynchronously, so the first requests may fail.
     */
    private fun scrape(port: Int): HttpResponse<String> {
        val client = HttpClient.newHttpClient()
        val request = HttpRequest
            .newBuilder(URI.create("http://localhost:$port/metrics"))
            .build()
        var lastError: IOException? = null
        repeat(SCRAPE_ATTEMPTS) {
            try {
                return client.send(request, BodyHandlers.ofString())
            } catch (e: IOException) {
                lastError = e
                Thread.sleep(SCRAPE_DELAY_MILLIS)
            }
        }
        throw AssertionError("Metrics endpoint not reachable", lastError)
    }

    companion object {
        private const val HTTP_OK = 200
        private const val SCRAPE_ATTEMPTS = 50
        private const val SCRAPE_DELAY_MILLIS = 100L
        private const val CLOSE_TIMEOUT_SECONDS = 10L
    }
}
