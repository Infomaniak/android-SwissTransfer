/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2024 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.swisstransfer.ui

import com.infomaniak.core.matomo.Matomo
import com.infomaniak.core.matomo.Matomo.TrackerAction
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoName
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoScreen
import com.infomaniak.multiplatform_swisstransfer.common.models.TransferDirection
import org.matomo.sdk.Tracker

object MatomoSwissTransfer : Matomo {

    override val tracker: Tracker by lazy(::buildTracker)
    override val siteId: Int = 24

    // Not exposed by the shared MatomoCategory enum yet
    private const val APP_REVIEW_CATEGORY = "appReview"

    //region Track global events
    fun trackEvent(
        category: MatomoCategory,
        name: MatomoName,
        action: TrackerAction = TrackerAction.CLICK,
        value: Float? = null,
    ) {
        trackEvent(category.value, name.value, action, value)
    }
    //endregion

    //region Track specific events
    fun trackTransferTypeEvent(name: MatomoName) {
        trackEvent(MatomoCategory.TransferType, name)
    }

    fun trackAppUpdateEvent(name: MatomoName) {
        trackEvent(MatomoCategory.AppUpdate, name)
    }

    fun trackNewTransferDataEvent(name: MatomoName) {
        trackEvent(MatomoCategory.NewTransferData, name, TrackerAction.DATA)
    }

    fun trackNewTransferEvent(name: MatomoName) {
        trackEvent(MatomoCategory.NewTransfer, name)
    }

    fun trackSettingsGlobalEmailLanguageEvent(name: String) {
        trackEvent(MatomoCategory.SettingsGlobalEmailLanguage.value, name)
    }

    fun trackSettingsLocalEmailLanguageEvent(name: String) {
        trackEvent(MatomoCategory.SettingsLocalEmailLanguage.value, name)
    }

    fun trackSettingsGlobalValidityPeriodEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SettingsGlobalValidityPeriod, name)
    }

    fun trackSettingsLocalValidityPeriodEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SettingsLocalValidityPeriod, name)
    }

    fun trackSettingsGlobalDownloadLimitEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SettingsGlobalDownloadLimit, name)
    }

    fun trackSettingsLocalDownloadLimitEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SettingsLocalDownloadLimit, name)
    }

    fun trackSettingsLocalPasswordEvent(name: MatomoName, value: Float? = null) {
        trackEvent(MatomoCategory.SettingsLocalPassword, name, value = value)
    }

    fun trackSettingsGlobalThemeEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SettingsGlobalTheme, name)
    }

    fun trackTransferEvent(direction: TransferDirection, name: MatomoName) {
        when (direction) {
            TransferDirection.SENT -> trackSentTransferEvent(name)
            TransferDirection.RECEIVED -> trackReceivedTransferEvent(name)
        }
    }

    fun trackSentTransferEvent(name: MatomoName) {
        trackEvent(MatomoCategory.SentTransfer, name)
    }

    fun trackReceivedTransferEvent(name: MatomoName) {
        trackEvent(MatomoCategory.ReceivedTransfer, name)
    }

    fun trackAppReviewEvent(name: String) {
        trackEvent(APP_REVIEW_CATEGORY, name)
    }

    fun trackDeleteTransferHistory(name: MatomoName) {
        trackEvent(MatomoCategory.DeleteTransferHistory, name)
    }

    fun trackAccountEvent(name: MatomoName) {
        trackEvent(MatomoCategory.Account, name)
    }

    fun trackMyAccount(name: MatomoName) {
        trackEvent(MatomoCategory.MyAccount, name)
    }

    fun trackSettings(name: MatomoName) {
        trackEvent(MatomoCategory.Settings, name)
    }

    fun trackSwitchUserBottomSheet(name: MatomoName) {
        trackEvent(MatomoCategory.SwitchUserBottomSheet, name)
    }
    //endregion

    //region Track screens
    fun trackScreen(screen: MatomoScreen) {
        trackScreen(path = "/$screen", title = screen.value)
    }
    //endregion
}
