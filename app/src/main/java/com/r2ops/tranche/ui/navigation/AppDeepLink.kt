package com.r2ops.tranche.ui.navigation

import android.content.Context
import android.content.Intent
import com.r2ops.tranche.MainActivity

sealed interface AppDeepLink {
    data class PlanDetail(val planId: Long) : AppDeepLink
    data class CardDetail(val cardId: Long) : AppDeepLink
    data object AddPlan : AppDeepLink
    data object Simulator : AppDeepLink
    data object Calendar : AppDeepLink
    data object ReviewQueue : AppDeepLink

    companion object {
        const val EXTRA_TARGET = "tranche_deep_link_target"
        const val EXTRA_ID = "tranche_deep_link_id"

        const val TARGET_PLAN_DETAIL = "plan_detail"
        const val TARGET_CARD_DETAIL = "card_detail"
        const val TARGET_ADD_PLAN = "add_plan"
        const val TARGET_SIMULATOR = "simulator"
        const val TARGET_CALENDAR = "calendar"
        const val TARGET_REVIEW_QUEUE = "review_queue"

        fun parse(target: String?, id: Long = -1L): AppDeepLink? = when (target) {
            TARGET_PLAN_DETAIL -> id.takeIf { it > 0L }?.let { PlanDetail(it) }
            TARGET_CARD_DETAIL -> id.takeIf { it > 0L }?.let { CardDetail(it) }
            TARGET_ADD_PLAN -> AddPlan
            TARGET_SIMULATOR -> Simulator
            TARGET_CALENDAR -> Calendar
            TARGET_REVIEW_QUEUE -> ReviewQueue
            else -> null
        }

        fun fromIntent(intent: Intent?): AppDeepLink? {
            if (intent == null) return null
            val target = intent.getStringExtra(EXTRA_TARGET)
            val id = intent.getLongExtra(EXTRA_ID, -1L)
            return parse(target, id)
        }

        fun toLaunchIntent(context: Context, deepLink: AppDeepLink): Intent {
            val (target, id) = when (deepLink) {
                is PlanDetail -> TARGET_PLAN_DETAIL to deepLink.planId
                is CardDetail -> TARGET_CARD_DETAIL to deepLink.cardId
                AddPlan -> TARGET_ADD_PLAN to -1L
                Simulator -> TARGET_SIMULATOR to -1L
                Calendar -> TARGET_CALENDAR to -1L
                ReviewQueue -> TARGET_REVIEW_QUEUE to -1L
            }
            return Intent(context, MainActivity::class.java).apply {
                action = "com.r2ops.tranche.action.DEEP_LINK_${target}_$id"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_TARGET, target)
                if (id > 0L) {
                    putExtra(EXTRA_ID, id)
                }
            }
        }
    }
}
