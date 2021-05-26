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

package com.netflix.graphql.dgs.metrics.micrometer

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

internal class SpectatorLimitedTagMetricResolverTest {

    companion object {
        private const val DEFAULT_LIMIT = 3
        private const val CUSTOM_LIMIT = 2
    }

    private val tagProps = DgsGraphQLMetricsProperties.TagsProperties(
        default = DgsGraphQLMetricsProperties.TagProperties(
            limiter = DgsGraphQLMetricsProperties.CardinalityLimiterProperties(
                kind = DgsGraphQLMetricsProperties.CardinalityLimiterKind.FIRST,
                limit = DEFAULT_LIMIT
            )
        ),
        map = mapOf(
            "some_tag" to DgsGraphQLMetricsProperties.TagProperties(
                limiter = DgsGraphQLMetricsProperties.CardinalityLimiterProperties(
                    kind = DgsGraphQLMetricsProperties.CardinalityLimiterKind.ROLLUP,
                    limit = CUSTOM_LIMIT
                )
            )
        )
    )

    private val resolver = SpectatorLimitedTagMetricResolver(tagProps)

    @Test
    fun `Limiter for defaults`() {
        val list = (0..DEFAULT_LIMIT).map { resolver.tag("some_default", it.toString()) }

        assertThat(list).isNotEmpty
        assertThat(list.map { it.get().key }.distinct())
            .hasOnlyOneElementSatisfying { assertThat(it).isEqualTo("some_default") }
        assertThat(list.mapIndexed { a, b -> a to b.get().value })
            .allSatisfy { (i, v) ->
                if (i < DEFAULT_LIMIT) {
                    assertThat(v).isEqualTo(i.toString())
                } else {
                    assertThat(v).isEqualTo("--others--")
                }
            }
    }

    @Test
    fun `Limiter for mapped tag`() {
        val list = (0..CUSTOM_LIMIT).map { resolver.tag("some_tag", it.toString()) }
        assertThat(list.map { it.get().key }.distinct())
            .hasOnlyOneElementSatisfying { assertThat(it).isEqualTo("some_tag") }
        assertThat(list.mapIndexed { a, b -> a to b.get().value })
            .allSatisfy { (i, v) ->
                if (i < CUSTOM_LIMIT) {
                    assertThat(v).isEqualTo(i.toString())
                } else {
                    assertThat(v).isEqualTo("--auto-rollup--")
                }
            }
    }
}
