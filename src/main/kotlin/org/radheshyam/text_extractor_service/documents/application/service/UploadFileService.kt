package org.radheshyam.text_extractor_service.documents.application.service

import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.springframework.web.multipart.MultipartFile

interface UploadFileService {
    fun extractTextsFromPdf(multipartFile: MultipartFile)
    fun extractTextsFromMdFile(file: MultipartFile)

    companion object {
        fun prepareMetadata(currentUserProvider: CurrentUserProvider): MutableMap<String, Any> {
            val user = currentUserProvider.get()
            return mutableMapOf<String, Any>("owner" to user.id.replace("-",""), "roles" to user.roles)
        }
        fun prepareMetadataForBooks(currentUserProvider: CurrentUserProvider): MutableMap<String, Any> {
            val user = currentUserProvider.get()
            return mutableMapOf<String, Any>("owner" to user.id.replace("-",""), "roles" to "public")
        }
    }

}
