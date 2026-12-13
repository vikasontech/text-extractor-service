package org.radheshyam.text_extractor_service.application.service.impl

import org.radheshyam.text_extractor_service.application.service.UploadFileService
import org.radheshyam.text_extractor_service.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.radheshyam.text_extractor_service.infrastructure.document.TikkaTextExtractorService
import org.slf4j.LoggerFactory
import org.springframework.ai.document.Document
import org.springframework.ai.document.id.JdkSha256HexIdGenerator
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.util.stream.IntStream

@Service
class UploadFileServiceImpl(
    private val tikkaTextExtractorService: TikkaTextExtractorService,
    private val tabulaTextExtractorService: TabulaTextExtractorService,
    private val vectorStore: VectorStore,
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
                ingest(t1, multipartFile.originalFilename!!)
//                it
            }
            .subscribe({
//                println(it)
//                uploadedFileEntity.deleteTempFile()
                log.info("Task completed") })
    }

    fun ingest(t1: String, originalFilename: String) {
        // 1. Split the full text into chunks
        val rawChunks: List<Document> = splitter.split(listOf(Document(t1)))
        val idGen = JdkSha256HexIdGenerator()

        // 2. Rebuild each chunk with stable metadata + content-based ID
        val chunks: MutableList<Document> = IntStream.range(0, rawChunks.size)
            .mapToObj({ i ->
                Document.builder()
                    .idGenerator(idGen)
                    .text(rawChunks[i].text)
                    .metadata(mutableMapOf<String, Any>("source" to originalFilename, "chunk" to i))
                    .build()
            })
            .toList()
        vectorStore.delete("source == '$originalFilename'");
        vectorStore.add(chunks);
    }
}