package io.github.hygorm10.ratelimitmessage

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono
import java.time.Duration

@RestController
@RequestMapping("/messages")
class MessageController {

    @GetMapping
    fun getMessage(@RequestHeader("X-Request-ID") requestId: String): Mono<String> {
        return Mono.just("Hello World! Id: $requestId")
//            .delayElement(Duration.ofSeconds(1))
    }

}