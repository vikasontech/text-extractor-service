package org.radheshyam.text_extractor_service.extractor.application.service.impl

import org.radheshyam.text_extractor_service.extractor.application.service.UploadFileService
import org.radheshyam.text_extractor_service.extractor.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.radheshyam.text_extractor_service.infrastructure.document.TikkaTextExtractorService
import org.radheshyam.text_extractor_service.vectordb.DocumentStoreService
import org.slf4j.LoggerFactory
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.io.File

@Service
class UploadFileServiceImpl(
    private val tikkaTextExtractorService: TikkaTextExtractorService,
    private val tabulaTextExtractorService: TabulaTextExtractorService,
    private val documentStoreService: DocumentStoreService
) : UploadFileService {
    private val log = LoggerFactory.getLogger(TikkaTextExtractorService::class.java)

    companion object {
        private val splitter = TokenTextSplitter.builder().build()   // default chunk size; tune as needed
    }

    override fun extractTextsFromPdf(multipartFile: MultipartFile) {
        val uploadedFileEntity = UploadedFileEntity(multipartFile, MediaType.APPLICATION_PDF)
        log.info("Uploading PDF file: {}", uploadedFileEntity.toString())
        val tikkaMono = Mono.fromCallable { tikkaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        val tabulaMono = Mono.fromCallable { tabulaTextExtractorService.extractor(uploadedFileEntity.getTempFile()) }
        Mono.zip(tikkaMono, tabulaMono)
            .subscribeOn(Schedulers.boundedElastic())
            .map {
                val t1 = it.t1
                documentStoreService.ingest(t1, multipartFile.originalFilename!!)
            }
            .subscribe({
                taskCompleted(uploadedFileEntity)
            })
    }

    override fun extractTextsFromMdFile(file: MultipartFile) {
        val uploadedFileEntity = UploadedFileEntity(file, MediaType.TEXT_MARKDOWN)
        log.info("Uploading MD file: {}", uploadedFileEntity.toString())
        val tempFile: File = uploadedFileEntity.getTempFile()
        Mono.just(tempFile)
            .subscribeOn(Schedulers.boundedElastic())
            .map { it.readText(Charsets.UTF_8) }
            .map { documentStoreService.ingest(it, file.originalFilename!!) }
            .subscribe({
                taskCompleted(uploadedFileEntity)
            })
    }

    private fun taskCompleted(uploadedFileEntity: UploadedFileEntity) {
        uploadedFileEntity.deleteTempFile()
        log.info("Task completed")
    }
}
