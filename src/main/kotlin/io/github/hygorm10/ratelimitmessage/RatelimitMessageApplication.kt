package io.github.hygorm10.ratelimitmessage

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class RatelimitMessageApplication

fun main(args: Array<String>) {
    runApplication<RatelimitMessageApplication>(*args)
}
