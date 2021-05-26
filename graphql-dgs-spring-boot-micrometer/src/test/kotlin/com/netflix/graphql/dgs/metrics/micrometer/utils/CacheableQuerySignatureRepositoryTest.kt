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

import com.netflix.graphql.dgs.metrics.micrometer.DgsGraphQLMicrometerAutoConfiguration
import com.netflix.graphql.dgs.metrics.micrometer.utils.CacheableQuerySignatureRepository.Companion.QUERY_SIG_CACHE
import com.netflix.graphql.dgs.metrics.micrometer.utils.SimpleQuerySignatureRepositoryTest.Companion.QUERY
import com.netflix.graphql.dgs.metrics.micrometer.utils.SimpleQuerySignatureRepositoryTest.Companion.expectedFooDoc
import com.netflix.graphql.dgs.metrics.micrometer.utils.SimpleQuerySignatureRepositoryTest.Companion.expectedFooSigHash
import graphql.execution.instrumentation.parameters.InstrumentationExecutionParameters
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.actuate.autoconfigure.metrics.cache.CacheMetricsAutoConfiguration
import org.springframework.boot.autoconfigure.cache.CacheAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.cache.CacheManager
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.util.AopTestUtils

@ExtendWith(SpringExtension::class)
@SpringBootTest(
    properties = [
        "debug:true",
        "logging.level.org.springframework.cache=TRACE",
        "management.metrics.dgs-graphql.caching.enabled:true",
    ],
    classes = [
        CacheAutoConfiguration::class,
        CacheMetricsAutoConfiguration::class,
        DgsGraphQLMicrometerAutoConfiguration.MetricsPropertiesConfiguration::class,
        DgsGraphQLMicrometerAutoConfiguration.MeterRegistryConfiguration::class,
        DgsGraphQLMicrometerAutoConfiguration.QuerySignatureRepositoryConfiguration::class
    ]
)
internal class CacheableQuerySignatureRepositoryTest {

    @Autowired
    @Qualifier("cacheableQuerySignatureRepository")
    lateinit var querySignatureRepository: QuerySignatureRepository

    @Autowired
    lateinit var cacheManager: CacheManager

    @Test
    fun `A CacheableQuerySignatureRepository is available`() {
        assertThat(querySignatureRepository).isNotNull

        val targetObj: CacheableQuerySignatureRepository =
            AopTestUtils.getUltimateTargetObject(querySignatureRepository)
        assertThat(targetObj).isNotNull
    }

    @Test
    fun `Is able to cache a query signature`() {
        val document = SimpleQuerySignatureRepositoryTest.parseQuery(QUERY)
        val parameters: InstrumentationExecutionParameters = mock(InstrumentationExecutionParameters::class.java)

        val queryHash = QuerySignatureRepository.queryHash(QUERY)
        val queryName = "Foo"

        Mockito.`when`(parameters.query).thenReturn(QUERY)
        Mockito.`when`(parameters.operation).thenReturn(queryName)

        val optQuerySignature = querySignatureRepository.get(document, parameters)

        assertThat(optQuerySignature).isNotEmpty
        val sig = optQuerySignature.get()
        assertThat(sig.value).isEqualToNormalizingWhitespace(expectedFooDoc)
        assertThat(sig.hash).isEqualTo(expectedFooSigHash)

        assertThat(querySignatureRepository.get(document, parameters)).isEqualTo(optQuerySignature)

        val expectedCacheKey = CacheableQuerySignatureRepository.CacheKey(queryHash, queryName)
        val cachedValue = cacheManager.getCache(QUERY_SIG_CACHE)?.get(expectedCacheKey)?.get()
        assertThat(cachedValue).isEqualTo(sig)
    }
}
