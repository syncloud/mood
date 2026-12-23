package org.syncloud.mood.engine.http

import java.io.IOException

class BodyTooLargeException(val limit: Long) : IOException("response body is larger than $limit bytes")
