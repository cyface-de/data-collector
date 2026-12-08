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
package de.cyface.collector.handler

import de.cyface.collector.model.User
import io.vertx.core.json.JsonObject
import io.vertx.ext.web.RoutingContext
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID
import io.vertx.ext.auth.User as VertxUser

/**
 * Tests which claims of the access token [AuthorizationHandler] accepts as
 * the username.
 */
class AuthorizationHandlerTest {

    private val id = UUID.randomUUID()

    @Test
    fun `Keycloak tokens provide the username as preferred_username`() {
        val context = contextWith(
            JsonObject().put("sub", "$id").put("preferred_username", "kc")
        )

        AuthorizationHandler().handle(context)

        assertThat(loggedInUser(context), equalTo(User(id, "kc")))
    }

    @Test
    fun `Tokens of other auth servers provide the username as username`() {
        val context = contextWith(
            JsonObject().put("sub", "$id").put("username", "partner")
        )

        AuthorizationHandler().handle(context)

        assertThat(loggedInUser(context), equalTo(User(id, "partner")))
    }

    @Test
    fun `preferred_username wins if a token has both claims`() {
        val context = contextWith(
            JsonObject()
                .put("sub", "$id")
                .put("preferred_username", "kc")
                .put("username", "partner")
        )

        AuthorizationHandler().handle(context)

        assertThat(loggedInUser(context), equalTo(User(id, "kc")))
    }

    @Test
    fun `A token without a username is unauthorized`() {
        val context = contextWith(JsonObject().put("sub", "$id"))

        AuthorizationHandler().handle(context)

        verify(context).fail(eq(HTTPStatus.UNAUTHORIZED), any())
        verify(context, never()).next()
    }

    private fun contextWith(accessToken: JsonObject): RoutingContext {
        val user = VertxUser.create(
            JsonObject(),
            JsonObject().put("accessToken", accessToken)
        )
        val context: RoutingContext = mock()
        whenever(context.user()).thenReturn(user)
        return context
    }

    private fun loggedInUser(context: RoutingContext): User {
        val captor = argumentCaptor<Any>()
        verify(context).put(eq("logged-in-user"), captor.capture())
        verify(context).next()
        return captor.firstValue as User
    }
}
