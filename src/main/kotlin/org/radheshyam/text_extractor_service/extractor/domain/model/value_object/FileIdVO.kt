package org.radheshyam.text_extractor_service.extractor.domain.model.value_object

import java.util.UUID

public class FileIdVO {
	private val id: String;

	constructor(id: String) {
		this.id = id
	}

	fun getId() = id

	companion object {
		fun generateId(): FileIdVO{
			return FileIdVO(UUID.randomUUID().toString())
		}
	}
}