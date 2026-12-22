package org.syncloud.mood.engine.model

class NotFoundException(detail: String) : Exception("not found: $detail")
