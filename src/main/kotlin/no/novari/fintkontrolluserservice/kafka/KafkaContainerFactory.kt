package no.novari.fintkontrolluserservice.kafka

import no.novari.cache.FintCache
import no.novari.fintkontrolluserservice.FintLinkUtils
import no.novari.kafka.starter.topic.KafkaTopics
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.TopicPartition
import org.apache.kafka.common.serialization.StringDeserializer
import org.slf4j.LoggerFactory
import org.springframework.boot.kafka.autoconfigure.KafkaConfigBuilder
import org.springframework.boot.kafka.autoconfigure.KafkaConnectionDetails
import org.springframework.boot.kafka.autoconfigure.KafkaProperties
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer
import org.springframework.kafka.listener.ConsumerSeekAware
import org.springframework.kafka.listener.ContainerProperties
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.kafka.listener.MessageListener
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer
import org.springframework.stereotype.Component
import org.springframework.util.backoff.FixedBackOff
import tools.jackson.databind.json.JsonMapper
import kotlin.reflect.KClass

@Component
class KafkaContainerFactory(
    private val kafkaProperties: KafkaProperties,
    private val kafkaConnectionDetails: KafkaConnectionDetails,
    private val jsonMapper: JsonMapper,
    private val kafkaTopics: KafkaTopics,
) {
    private val logger = LoggerFactory.getLogger(KafkaContainerFactory::class.java)

    fun <T : Any> createContainer(
        topicName: String,
        consumingClass: KClass<T>,
        cache: FintCache<String, T>,
        handler: (String, T?) -> Unit = { _, _ -> },
    ): ConcurrentMessageListenerContainer<String, T> {
        val consumerFactory =
            DefaultKafkaConsumerFactory(
                KafkaConfigBuilder
                    .of(kafkaProperties)
                    .consumer()
                    .withConnectionDetails(kafkaConnectionDetails)
                    .build(),
                StringDeserializer(),
                JacksonJsonDeserializer(consumingClass.java, jsonMapper, false),
            )
        val container =
            ConcurrentMessageListenerContainer(
                consumerFactory,
                ContainerProperties(kafkaTopics.entity(topicName).name),
            )

        container.commonErrorHandler = DefaultErrorHandler(FixedBackOff(0L, 0L))
        container.setupMessageListener(
            object : MessageListener<String, T>, ConsumerSeekAware {
                override fun onMessage(record: ConsumerRecord<String, T>) {
                    val key = FintLinkUtils.getSystemIdFromMessageKey(record.key())
                    val value = record.value()

                    if (value == null) {
                        cache.remove(key)
                        logger.debug("$topicName :: Removed $key from cache after tombstone")
                    } else {
                        cache.put(key, value)
                        logger.debug("$topicName :: Added $key to cache from record key: ${record.key()}")
                    }

                    handler(key, value)
                }

                override fun onPartitionsAssigned(
                    assignments: Map<TopicPartition, Long>,
                    callback: ConsumerSeekAware.ConsumerSeekCallback,
                ) {
                    logger.debug("Seeking offset to beginning on assignments: {}", assignments)
                    callback.seekToBeginning(assignments.keys)
                }
            },
        )

        return container
    }
}
