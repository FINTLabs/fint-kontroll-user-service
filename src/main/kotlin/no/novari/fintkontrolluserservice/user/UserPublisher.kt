package no.novari.fintkontrolluserservice.user

import no.novari.kafka.starter.producer.send
import no.novari.kafka.starter.topic.EntityCleanupFrequency
import no.novari.kafka.starter.topic.EntityTopicConfig
import no.novari.kafka.starter.topic.KafkaTopics
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaAdmin
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class UserPublisher(
    private val kafkaTemplate: KafkaTemplate<String, User>,
    kafkaAdmin: KafkaAdmin,
    kafkaTopics: KafkaTopics,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val topic = kafkaTopics.entity("kontrolluser")

    init {
        kafkaAdmin.createOrModifyTopics(
            kafkaTopics.newTopic(
                topic,
                EntityTopicConfig(
                    nullValueRetention = Duration.ofDays(7),
                    cleanupFrequency = EntityCleanupFrequency.NORMAL,
                    partitions = 1,
                ),
            ),
        )
    }

    fun publish(user: User) {
        logger.debug("Publishing kontrolluser resourceId={}, status={}", user.resourceId, user.status)
        kafkaTemplate.send(topic, user.resourceId, user)
    }

    fun publishAll(
        trigger: String,
        users: Collection<User>,
    ): Int {
        logger.info("Republishing {} kontrollusers triggered by {}", users.size, trigger)
        users.forEach(::publish)
        return users.size
    }

    fun publishTombstone(resourceId: String) {
        kafkaTemplate.send(topic, resourceId, null)
    }
}
