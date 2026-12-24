package org.radheshyam.text_extractor_service

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class TextExtractorServiceApplication

fun main(args: Array<String>) {
	runApplication<TextExtractorServiceApplication>(*args)
}
