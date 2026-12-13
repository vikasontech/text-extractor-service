package org.radheshyam.text_extractor_service.vectordb

interface VectorStoreService {
    fun ingest(t1: String, originalFilename: String)
}