package org.radheshyam.text_extractor_service.extractor.application.service.impl

import org.radheshyam.text_extractor_service.extractor.application.service.UploadFileService
import org.radheshyam.text_extractor_service.extractor.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.radheshyam.text_extractor_service.infrastructure.document.TikkaTextExtractorService
import org.radheshyam.text_extractor_service.vectordb.VectorStoreService
import org.slf4j.LoggerFactory
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers

@Service
class UploadFileServiceImpl(
    private val tikkaTextExtractorService: TikkaTextExtractorService,
    private val tabulaTextExtractorService: TabulaTextExtractorService,
    private val vectorStoreService: VectorStoreService
) : UploadFileService {
    private val log = LoggerFactory.getLogger(TikkaTextExtractorService::class.java)

    companion object {
        private val splitter = TokenTextSplitter.builder().build()   // default chunk size; tune as needed
    }

    override fun extractTexts(multipartFile: MultipartFile) {
        val uploadedFileEntity = UploadedFileEntity(multipartFile)
        log.info(uploadedFileEntity.toString())
        val tikkaMono = Mono.fromCallable { tikkaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        val tabulaMono = Mono.fromCallable { tabulaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        Mono.zip(tikkaMono, tabulaMono)
            .subscribeOn(Schedulers.boundedElastic())
            .map {
                val t1 = it.t1
                vectorStoreService.ingest(t1, multipartFile.originalFilename!!)
//                it
            }
            .subscribe({
//                println(it)
//                uploadedFileEntity.deleteTempFile()
                log.info("Task completed")
            })
    }
}
