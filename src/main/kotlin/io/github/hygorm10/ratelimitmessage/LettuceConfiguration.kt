package io.github.hygorm10.ratelimitmessage

import io.lettuce.core.RedisClient
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class LettuceConfiguration {

    @Bean
    fun redisClient(@Value("\${spring.data.redis.port}") port: String): RedisClient {
        return RedisClient.create("redis://localhost:$port/")
    }

}