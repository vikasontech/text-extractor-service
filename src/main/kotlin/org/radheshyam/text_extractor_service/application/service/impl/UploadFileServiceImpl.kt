package org.radheshyam.text_extractor_service.application.service.impl

import org.apache.commons.exec.OS
import org.radheshyam.text_extractor_service.application.service.UploadFileService
import org.radheshyam.text_extractor_service.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.radheshyam.text_extractor_service.infrastructure.document.TikkaTextExtractorService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers

@Service
class UploadFileServiceImpl(
    private val tikkaTextExtractorService: TikkaTextExtractorService,
    private val tabulaTextExtractorService: TabulaTextExtractorService
) : UploadFileService {
    private val log = LoggerFactory.getLogger(TikkaTextExtractorService::class.java)

    override fun extractTexts(multipartFile: MultipartFile) {
        val uploadedFileEntity = UploadedFileEntity(multipartFile)
        log.info(uploadedFileEntity.toString())
        val tikkaMono = Mono.fromCallable { tikkaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        val tabulaMono = Mono.fromCallable { tabulaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        Mono.zip(tikkaMono, tabulaMono)
            .subscribeOn(Schedulers.boundedElastic())

            .subscribe({
                println(it)
//                uploadedFileEntity.deleteTempFile()
                log.info("Task completed") })
    }
}