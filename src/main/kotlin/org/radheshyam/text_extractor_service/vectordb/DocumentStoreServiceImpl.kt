package org.radheshyam.text_extractor_service.vectordb

import org.springframework.ai.document.Document
import org.springframework.ai.document.id.JdkSha256HexIdGenerator
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.stereotype.Component
import java.util.stream.IntStream

@Component
class DocumentStoreServiceImpl(
    private val vectorStore: VectorStore,
) : DocumentStoreService {

    override fun ingest(t1: String, originalFilename: String, prepareMetadata: MutableMap<String, Any>) {
        // 1. Split the full text into chunks
        val rawChunks: List<Document> = splitter.split(listOf(Document(t1)))
        val idGen = JdkSha256HexIdGenerator()
        prepareMetadata["source"] =  originalFilename
        // 2. Rebuild each chunk with stable metadata + content-based ID
        val chunks: MutableList<Document> = IntStream.range(0, rawChunks.size)
            .mapToObj({ i ->
                prepareMetadata["chunk"] =  i
                Document.builder()
                    .idGenerator(idGen)
                    .text(rawChunks[i].text)
                    .metadata(prepareMetadata)
                    .build()
            })
            .toList()
        vectorStore.delete("source == '$originalFilename' && owner == '${prepareMetadata["owner"]}'")
        vectorStore.add(chunks);
    }

    companion object {
        private val splitter = TokenTextSplitter.builder()
            .withChunkSize(400)          // named chunkSize(...) in some versions, Smaller chunks usually also give more precise search results.
            .build()   // default chunk size; tune as needed
    }

}