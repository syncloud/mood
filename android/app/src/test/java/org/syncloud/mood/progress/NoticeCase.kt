package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity

data class NoticeCase(val name: String, val activity: Activity, val expected: RefreshNotice, val indeterminate: Boolean)
