/*
 * Copyright 2021 Netflix, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.netflix.graphql.dgs.metrics.micrometer.utils

import com.netflix.graphql.dgs.metrics.micrometer.DgsGraphQLMetricsProperties
import com.netflix.graphql.dgs.metrics.micrometer.DgsMeterRegistrySupplier
import graphql.language.Document
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.cache.Cache
import org.springframework.cache.CacheManager
import java.util.*

open class CacheableQuerySignatureRepository(
    properties: DgsGraphQLMetricsProperties,
    meterRegistrySupplier: DgsMeterRegistrySupplier,
    private val cacheManager: CacheManager
) : SimpleQuerySignatureRepository(properties, meterRegistrySupplier) {

    lateinit var cache: Cache

    companion object {
        private val log: Logger = LoggerFactory.getLogger(CacheableQuerySignatureRepository::class.java)
        const val QUERY_SIG_CACHE = "dgs-querySignatureCache"
    }

    override fun computeQuerySignature(
        queryHash: String,
        queryName: String?,
        document: Document
    ): QuerySignatureRepository.QuerySignature {
        val key = CacheKey(queryHash, queryName)
        log.debug("Computing query signature for query with cache key: {}.", key)
        return cache.get(key) { super.computeQuerySignature(queryHash, queryName, document) }
    }

    override fun afterPropertiesSet() {
        super.afterPropertiesSet()
        cache = Objects.requireNonNull(
            cacheManager.getCache(QUERY_SIG_CACHE),
            "Expected the CacheManager[$cacheManager] to provide an instance of a cache[$QUERY_SIG_CACHE]!"
        )
    }

    internal data class CacheKey(val hash: String, val name: String?)
}
