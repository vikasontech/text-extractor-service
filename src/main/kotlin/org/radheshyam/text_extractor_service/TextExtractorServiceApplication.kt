package org.radheshyam.text_extractor_service

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
class TextExtractorServiceApplication

fun main(args: Array<String>) {
	runApplication<TextExtractorServiceApplication>(*args)
}
