package org.syncloud.mood.engine.analysis

class EmbedException(val permanent: Boolean, val detail: String) : Exception(detail)
