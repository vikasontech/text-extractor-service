package org.radheshyam.text_extractor_service.infrastructure.document.impl

import org.apache.tika.Tika
import org.radheshyam.text_extractor_service.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TikkaTextExtractorService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File


@Component
class TikkaTextExtractorServiceImpl : TikkaTextExtractorService {
    companion object {
        private val log = LoggerFactory.getLogger(TikkaTextExtractorServiceImpl::class.java)
    }

    override fun extractor(file: File): String {
        val tika = Tika()
        return tika.parseToString(file)
    }

    override fun extractor(uploadedFileEntity: UploadedFileEntity): String {
        log.info(uploadedFileEntity.toString())
        try {
            println(2)
            Thread.sleep(java.time.Duration.ofSeconds(5).toMillis())
        }catch (ex: InterruptedException) {}
        return "Tikka result"
    }
}