package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity

data class BadgeCase(val name: String, val activity: Activity, val expected: ProgressBadge?)
