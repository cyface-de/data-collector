/*
 * Copyright 2024 Cyface GmbH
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
package de.cyface.collector.model.metadata

import de.cyface.collector.model.FormAttributes
import io.vertx.core.MultiMap
import io.vertx.core.json.JsonObject

/**
 * Interface for metadata classes.
 *
 * @author Klemens Muthmann
 */
interface MetaData {
    /**
     * Converts the metadata to a JSON object.
     */
    fun toJson(): JsonObject

    companion object {
        /**
         * Maximum size of a metadata field, with plenty space for future development. Prevents attackers from putting
         * arbitrary long data into these fields.
         */
        const val MAX_GENERIC_METADATA_FIELD_LENGTH = 30
    }
}

/**
 * Reads a mandatory metadata field from the request headers.
 *
 * @param attribute The metadata field to read.
 * @return The value of the field.
 * @throws IllegalArgumentException If the headers miss the field.
 */
fun MultiMap.requireField(attribute: FormAttributes): String =
    requireNotNull(get(attribute.value)) {
        "Data incomplete ${attribute.value} was missing!"
    }
