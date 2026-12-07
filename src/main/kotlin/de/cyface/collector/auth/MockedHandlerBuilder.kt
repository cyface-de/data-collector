/*
 * Copyright 2023-2025 Cyface GmbH
 *
 * This file is part of the Cyface Data Collector.
 *
 * The Cyface Data Collector is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * The Cyface Data Collector is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with the Cyface Data Collector. If not, see <http://www.gnu.org/licenses/>.
 */
package de.cyface.collector.auth

import io.vertx.core.Future
import io.vertx.core.json.JsonObject
import io.vertx.ext.auth.impl.UserImpl
import io.vertx.ext.web.Router
import io.vertx.ext.web.handler.AuthenticationHandler
import io.vertx.ext.web.handler.SimpleAuthenticationHandler
import java.util.UUID

/**
 * Mocked OAuth2 builder which creates an OAuth2 handler for testing.
 *
 * @author Armin Schnabel
 * @author Klemens Muthmann
 */
class MockedHandlerBuilder : AuthHandlerBuilder {

    override suspend fun create(apiRouter: Router): AuthenticationHandler =
        SimpleAuthenticationHandler.create().authenticate {
            val accessToken = JsonObject()
                .put("preferred_username", "test-user")
                .put("sub", UUID.randomUUID().toString())
            val principal = JsonObject().put("access_token", "mocked-token")
            val attributes = JsonObject().put("accessToken", accessToken)
            Future.succeededFuture(UserImpl(principal, attributes))
        }
}
