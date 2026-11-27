package com.nebulatech.installmentpulse.data.local

import androidx.room.TypeConverter
import com.nebulatech.installmentpulse.domain.model.CardNetwork
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.MessageSource
import com.nebulatech.installmentpulse.domain.model.MessageType
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.model.ReviewStatus
import java.time.Instant
import java.time.LocalDate

class Converters {

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun toInstant(epochMilli: Long?): Instant? = epochMilli?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun fromCardNetwork(value: CardNetwork): String = value.name

    @TypeConverter
    fun toCardNetwork(value: String): CardNetwork = CardNetwork.valueOf(value)

    @TypeConverter
    fun fromPlanStatus(value: PlanStatus): String = value.name

    @TypeConverter
    fun toPlanStatus(value: String): PlanStatus = PlanStatus.valueOf(value)

    @TypeConverter
    fun fromInstallmentStatus(value: InstallmentStatus): String = value.name

    @TypeConverter
    fun toInstallmentStatus(value: String): InstallmentStatus = InstallmentStatus.valueOf(value)

    @TypeConverter
    fun fromMessageSource(value: MessageSource): String = value.name

    @TypeConverter
    fun toMessageSource(value: String): MessageSource = MessageSource.valueOf(value)

    @TypeConverter
    fun fromMessageType(value: MessageType): String = value.name

    @TypeConverter
    fun toMessageType(value: String): MessageType = MessageType.valueOf(value)

    @TypeConverter
    fun fromReviewStatus(value: ReviewStatus): String = value.name

    @TypeConverter
    fun toReviewStatus(value: String): ReviewStatus = ReviewStatus.valueOf(value)
}
