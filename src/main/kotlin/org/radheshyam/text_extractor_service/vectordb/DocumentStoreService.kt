package org.radheshyam.text_extractor_service.vectordb

interface DocumentStoreService {
    fun ingest(t1: String, originalFilename: String, prepareMetadata: MutableMap<String, Any>)
}