package com.r2ops.tranche.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector
import com.r2ops.tranche.domain.model.PlanCategory

fun planIconFor(title: String, category: String?): ImageVector {
    val lower = title.lowercase()
    return when {
        "insurance" in lower || "policy" in lower || "assurance" in lower || "premium" in lower -> Icons.Rounded.VerifiedUser
        "vehicle" in lower || "car" in lower || "bike" in lower || "motor" in lower || "tire" in lower -> Icons.Rounded.DirectionsCar
        "iphone" in lower || "phone" in lower || "galaxy" in lower || "pixel" in lower -> Icons.Rounded.Smartphone
        "macbook" in lower || "laptop" in lower || "notebook" in lower -> Icons.Rounded.LaptopMac
        "camera" in lower || "sony a7" in lower || "canon" in lower || "nikon" in lower -> Icons.Rounded.PhotoCamera
        "tv" in lower || "oled" in lower || "monitor" in lower || "display" in lower -> Icons.Rounded.Tv
        "chair" in lower || "sofa" in lower || "desk" in lower || "herman" in lower || "bed" in lower -> Icons.Rounded.Chair
        "headphone" in lower || "bose" in lower || "airpods" in lower -> Icons.Rounded.Headphones
        "flight" in lower || "tokyo" in lower || "hotel" in lower || "airline" in lower -> Icons.Rounded.FlightTakeoff
        "gym" in lower || "fitness" in lower || "peloton" in lower -> Icons.Rounded.FitnessCenter
        "jewel" in lower || "gold" in lower || "diamond" in lower || "watch" in lower -> Icons.Rounded.Diamond
        "solar" in lower || "utility" in lower || "electric" in lower || "water" in lower || "bill" in lower -> Icons.Rounded.Bolt
        "tuition" in lower || "course" in lower || "university" in lower || "school" in lower -> Icons.Rounded.School
        else -> categoryIconFor(PlanCategory.fromString(category))
    }
}

fun categoryIconFor(category: PlanCategory): ImageVector = when (category) {
    PlanCategory.ELECTRONICS -> Icons.Rounded.Devices
    PlanCategory.INSURANCE -> Icons.Rounded.VerifiedUser
    PlanCategory.AUTOMOTIVE -> Icons.Rounded.DirectionsCar
    PlanCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
    PlanCategory.HOME_APPLIANCES -> Icons.Rounded.Kitchen
    PlanCategory.FURNITURE -> Icons.Rounded.Chair
    PlanCategory.HEALTH -> Icons.Rounded.HealthAndSafety
    PlanCategory.EDUCATION -> Icons.Rounded.School
    PlanCategory.UTILITIES -> Icons.Rounded.Bolt
    PlanCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    PlanCategory.JEWELRY -> Icons.Rounded.Diamond
    PlanCategory.FITNESS -> Icons.Rounded.FitnessCenter
    PlanCategory.DINING -> Icons.Rounded.Restaurant
    PlanCategory.SUBSCRIPTIONS -> Icons.Rounded.Subscriptions
    PlanCategory.OTHER -> Icons.Rounded.ReceiptLong
}
