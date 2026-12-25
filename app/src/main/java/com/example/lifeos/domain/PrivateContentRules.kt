package com.example.lifeos.domain

import com.example.lifeos.domain.model.Task

/**
 * S10 gizli içerik: dış yüzeylerde (bildirim, widget, digest) özel kayıt metni gizlenir.
 * Son uygulamalar için pencere güvenliği ve kısayoldan açma kilidi buradan kararlaştırılır.
 */
object PrivateContentRules {
    fun visibleInWidget(task: Task): Boolean = !task.isPrivate

    fun externalTitle(
        task: Task,
        privatePlaceholder: String,
    ): String = if (task.isPrivate) privatePlaceholder else task.title

    fun externalDescription(task: Task): String =
        if (task.isPrivate) "" else task.description

    fun digestLine(
        title: String,
        isPrivate: Boolean,
        privatePlaceholder: String,
    ): String = if (isPrivate) privatePlaceholder else title

    /**
     * Kilit ekranı veya ekranda özel içerik varken son uygulamalar önizlemesini kapatır.
     */
    fun shouldSecureWindow(
        unlocked: Boolean,
        appLockEnabled: Boolean,
        privateContentOnScreen: Boolean,
    ): Boolean =
        (appLockEnabled && !unlocked) || privateContentOnScreen
}
