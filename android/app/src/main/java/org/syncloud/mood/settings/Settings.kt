package org.syncloud.mood.settings

data class Settings(
    val clientId: String,
    val mainView: MainView = MainView.CUBE,
)
