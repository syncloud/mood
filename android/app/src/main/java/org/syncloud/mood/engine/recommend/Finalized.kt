package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.Recommendation

class Finalized(val recommendations: List<Recommendation>, val pool: List<PoolTrack>, val error: Throwable?)
