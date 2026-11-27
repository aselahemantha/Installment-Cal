package com.nebulatech.installmentpulse.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.ui.graphics.vector.ImageVector
import com.nebulatech.installmentpulse.domain.model.PlanCategory

fun planIconFor(title: String, category: String?): ImageVector {
    val lower = title.lowercase()
    return when {
        "iphone" in lower || "phone" in lower || "galaxy" in lower || "pixel" in lower -> Icons.Rounded.Smartphone
        "macbook" in lower || "laptop" in lower || "notebook" in lower -> Icons.Rounded.LaptopMac
        "camera" in lower || "sony a7" in lower || "canon" in lower || "nikon" in lower -> Icons.Rounded.PhotoCamera
        "tv" in lower || "oled" in lower || "monitor" in lower || "display" in lower -> Icons.Rounded.Tv
        "chair" in lower || "sofa" in lower || "desk" in lower || "herman" in lower -> Icons.Rounded.Chair
        "headphone" in lower || "bose" in lower || "airpods" in lower -> Icons.Rounded.Headphones
        "flight" in lower || "tokyo" in lower || "hotel" in lower || "airline" in lower -> Icons.Rounded.FlightTakeoff
        else -> categoryIconFor(PlanCategory.fromString(category))
    }
}

fun categoryIconFor(category: PlanCategory): ImageVector = when (category) {
    PlanCategory.ELECTRONICS -> Icons.Rounded.Devices
    PlanCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
    PlanCategory.HOME_APPLIANCES -> Icons.Rounded.Chair
    PlanCategory.HEALTH -> Icons.Rounded.HealthAndSafety
    PlanCategory.EDUCATION -> Icons.Rounded.School
    PlanCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    PlanCategory.OTHER -> Icons.Rounded.ShoppingBag
}
