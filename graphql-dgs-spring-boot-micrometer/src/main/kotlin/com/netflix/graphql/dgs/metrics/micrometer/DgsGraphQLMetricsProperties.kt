package com.netflix.graphql.dgs.metrics.micrometer

import org.springframework.boot.actuate.autoconfigure.metrics.AutoTimeProperties
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.NestedConfigurationProperty
import org.springframework.boot.context.properties.bind.DefaultValue

@ConfigurationProperties("management.metrics.dgs-graphql")
data class DgsGraphQLMetricsProperties(
    /** Auto-timed queries settings. */
    @NestedConfigurationProperty
    var autotime: AutoTimeProperties = AutoTimeProperties(),
    /** Settings that can be used to limit some of the tag metrics used by DGS. */
    @NestedConfigurationProperty
    var tags: TagsProperties = TagsProperties()
) {

    data class TagsProperties(
        /** Default tag settings that will be used if more specific tag settings are not available. */
        @NestedConfigurationProperty
        var default: TagProperties = TagProperties(),
        /**
         * Map that can be used to specify the properties for a particular tag where
         * the key will be the _tag name_. For example, let's assume a properties file where we want to disable
         * the `gql.query.sig.hash` tag. We will then proceed with the following property.
         *
         * ```
         * management.metrics.dgs-graphql.tags.map[gql.query.sig.hash].enabled=false",
         * ```
         */
        @DefaultValue
        var map: Map<String, TagProperties> = mutableMapOf()
    )

    data class TagProperties(
        /** If this tag should be enabled or not.*/
        @DefaultValue("true")
        var enabled: Boolean = true,
        /** Cardinality limiter settings for this tag. */
        @NestedConfigurationProperty
        var limiter: CardinalityLimiterProperties = CardinalityLimiterProperties()
    )

    data class CardinalityLimiterProperties(
        /** The kind of cardinality limiter. */
        @DefaultValue("FIRST")
        var kind: CardinalityLimiterKind = CardinalityLimiterKind.FIRST,
        /** The limit that will apply for this tag.
         * The interpretation of this limit depends on the cardinality limiter itself. */
        @DefaultValue("100")
        var limit: Int = 100
    )

    enum class CardinalityLimiterKind {
        /** Restrict the cardinality of the input to the first n values that are seen. */
        FIRST,

        /** Restrict the cardinality of the input to the top n values based on the frequency of the lookup. */
        FREQUENCY,

        /** Rollup the values if the cardinality exceeds n. This limiter will leave the values alone as long as the
         * cardinality stays within the limit. After that all values will get mapped to constant. */
        ROLLUP
    }
}
