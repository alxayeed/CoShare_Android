package com.raindropstudio.coshare.feature.tour

import androidx.annotation.StringRes
import com.raindropstudio.coshare.R

/** Which real screen (filled with sample data) a step is shown on. */
enum class TourScreen { HOME, FEED, SUMMARY, CHAT, DETAILS }

data class TourStep(
  val screen: TourScreen,
  val target: TourTarget,
  @StringRes val titleRes: Int,
  @StringRes val bodyRes: Int,
)

/** The walkthrough, in the order a new person meets the app. */
object TourSteps {
  val all: List<TourStep> = listOf(
    TourStep(TourScreen.HOME, TourTarget.HOME_FAB, R.string.tour_home_fab_title, R.string.tour_home_fab_body),
    TourStep(TourScreen.HOME, TourTarget.HOME_PROJECT, R.string.tour_home_project_title, R.string.tour_home_project_body),
    TourStep(TourScreen.FEED, TourTarget.FEED_FILTERS, R.string.tour_feed_filters_title, R.string.tour_feed_filters_body),
    TourStep(TourScreen.FEED, TourTarget.FEED_TOTALS, R.string.tour_feed_totals_title, R.string.tour_feed_totals_body),
    TourStep(TourScreen.FEED, TourTarget.RECORD_MONEY, R.string.tour_record_title, R.string.tour_record_body),
    TourStep(TourScreen.SUMMARY, TourTarget.SUMMARY_CASH, R.string.tour_cash_title, R.string.tour_cash_body),
    TourStep(TourScreen.SUMMARY, TourTarget.SUMMARY_ROUND, R.string.tour_round_title, R.string.tour_round_body),
    TourStep(TourScreen.SUMMARY, TourTarget.SUMMARY_WHO, R.string.tour_who_title, R.string.tour_who_body),
    TourStep(TourScreen.CHAT, TourTarget.CHAT_COMPOSER, R.string.tour_chat_title, R.string.tour_chat_body),
    TourStep(TourScreen.DETAILS, TourTarget.DETAILS_INVITE, R.string.tour_details_title, R.string.tour_details_body),
  )
}
