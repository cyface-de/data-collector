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
package de.cyface.collector.handler.upload

import de.cyface.collector.handler.exception.Unparsable
import de.cyface.collector.model.FormAttributes
import de.cyface.collector.model.metadata.requireField
import io.vertx.core.MultiMap
import io.vertx.core.http.HttpServerRequest
import io.vertx.core.http.impl.headers.HeadersMultiMap
import io.vertx.ext.web.RoutingContext
import org.hamcrest.CoreMatchers.equalTo
import org.hamcrest.MatcherAssert.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

/**
 * Tests the helpers in `Utils.kt` and [requireField] for requests that miss
 * a header or the session.
 */
class UtilsTest {

    @Test
    fun `A request without Content-Range has no valid content range`() {
        val request = request(HeadersMultiMap())

        assertThat(request.hasValidContentRange(), equalTo(false))
    }

    @Test
    fun `A request with a known size has a valid content range`() {
        val headers = HeadersMultiMap().add("Content-Range", "bytes */4")

        assertThat(request(headers).hasValidContentRange(), equalTo(true))
    }

    @Test
    fun `Reading the content range without Content-Range is unparsable`() {
        val request = request(HeadersMultiMap())

        assertThrows<Unparsable> { request.contentRange(4L) }
    }

    @Test
    fun `Reading the content range of a request works`() {
        val headers = HeadersMultiMap().add("Content-Range", "bytes 0-3/4")

        val contentRange = request(headers).contentRange(4L)

        assertThat(contentRange.totalBytes, equalTo(4L))
    }

    @Test
    fun `A context without a session fails with an IllegalStateException`() {
        val context: RoutingContext = mock()

        assertThrows<IllegalStateException> { context.requireSession() }
    }

    @Test
    fun `A missing metadata header fails with an IllegalArgumentException`() {
        val headers = HeadersMultiMap()

        assertThrows<IllegalArgumentException> {
            headers.requireField(FormAttributes.MODALITY)
        }
    }

    @Test
    fun `A present metadata header is read`() {
        val headers = HeadersMultiMap()
            .add(FormAttributes.MODALITY.value, "BICYCLE")

        assertThat(
            headers.requireField(FormAttributes.MODALITY),
            equalTo("BICYCLE")
        )
    }

    private fun request(headers: MultiMap): HttpServerRequest = mock {
        on { headers() } doReturn headers
    }
}
