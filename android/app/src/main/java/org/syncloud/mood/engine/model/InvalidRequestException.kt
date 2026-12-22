package org.syncloud.mood.engine.model

class InvalidRequestException(detail: String) : Exception("invalid request: $detail")
