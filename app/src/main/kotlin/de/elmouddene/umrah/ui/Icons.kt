package de.elmouddene.umrah.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocCategory
import de.elmouddene.umrah.core.EntryType

@Composable
fun Ico(@DrawableRes id: Int, description: String? = null, modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color = LocalContentColor.current) =
    Icon(painterResource(id), description, modifier.size(size), tint)

@get:DrawableRes
val EntryType?.icon: Int
    get() = when (this) {
        EntryType.FLIGHT -> R.drawable.ph_airplane_tilt
        EntryType.TRAIN -> R.drawable.ph_train
        EntryType.TAXI -> R.drawable.ph_taxi
        EntryType.HOTEL -> R.drawable.ph_bed
        EntryType.MOSQUE -> R.drawable.ph_mosque
        EntryType.FOOD -> R.drawable.ph_fork_knife
        EntryType.VISIT -> R.drawable.ph_map_pin
        EntryType.HEALTH -> R.drawable.ph_first_aid_kit
        EntryType.HELP -> R.drawable.ph_wheelchair
        EntryType.TASK -> R.drawable.ph_check_square
        EntryType.HOME -> R.drawable.ph_house
        EntryType.MONEY -> R.drawable.ph_coins
        EntryType.PHONE -> R.drawable.ph_device_mobile
        EntryType.LUGGAGE -> R.drawable.ph_suitcase_rolling
        EntryType.INFO, null -> R.drawable.ph_info
    }

@get:StringRes
val EntryType.label: Int
    get() = when (this) {
        EntryType.FLIGHT -> R.string.type_flight
        EntryType.TRAIN -> R.string.type_train
        EntryType.TAXI -> R.string.type_taxi
        EntryType.HOTEL -> R.string.type_hotel
        EntryType.MOSQUE -> R.string.type_mosque
        EntryType.FOOD -> R.string.type_food
        EntryType.VISIT -> R.string.type_visit
        EntryType.HEALTH -> R.string.type_health
        EntryType.HELP -> R.string.type_help
        EntryType.TASK -> R.string.type_task
        EntryType.HOME -> R.string.type_home
        EntryType.MONEY -> R.string.type_money
        EntryType.PHONE -> R.string.type_phone
        EntryType.LUGGAGE -> R.string.type_luggage
        EntryType.INFO -> R.string.type_info
    }

@get:DrawableRes
val DocCategory.icon: Int
    get() = when (this) {
        DocCategory.IDENTITY -> R.drawable.ph_identification_card
        DocCategory.TRAVEL -> R.drawable.ph_ticket
        DocCategory.STAY -> R.drawable.ph_bed
        DocCategory.HEALTH -> R.drawable.ph_first_aid_kit
        DocCategory.INSURANCE -> R.drawable.ph_shield_check
        DocCategory.OTHER -> R.drawable.ph_files
    }

private val fieldIcons = mapOf(
    "id" to R.drawable.ph_identification_card, "flight" to R.drawable.ph_airplane_tilt, "train" to R.drawable.ph_train, "ticket" to R.drawable.ph_ticket,
    "shield" to R.drawable.ph_shield_check, "heart" to R.drawable.ph_heartbeat, "syringe" to R.drawable.ph_syringe, "blood" to R.drawable.ph_drop,
    "wheelchair" to R.drawable.ph_wheelchair, "phone" to R.drawable.ph_phone, "map" to R.drawable.ph_map_pin, "mail" to R.drawable.ph_envelope,
    "key" to R.drawable.ph_key, "money" to R.drawable.ph_coins, "cake" to R.drawable.ph_cake, "work" to R.drawable.ph_briefcase, "home" to R.drawable.ph_house,
    "date" to R.drawable.ph_calendar_blank, "time" to R.drawable.ph_clock, "bed" to R.drawable.ph_bed, "globe" to R.drawable.ph_globe_hemisphere_west,
    "car" to R.drawable.ph_car, "wifi" to R.drawable.ph_wifi_high, "link" to R.drawable.ph_link, "user" to R.drawable.ph_user, "baby" to R.drawable.ph_baby,
    "school" to R.drawable.ph_graduation_cap, "hash" to R.drawable.ph_hash, "luggage" to R.drawable.ph_suitcase_rolling, "health" to R.drawable.ph_first_aid_kit,
    "scale" to R.drawable.ph_scales, "seal" to R.drawable.ph_seal_check, "mobile" to R.drawable.ph_device_mobile, "warning" to R.drawable.ph_warning,
    "mosque" to R.drawable.ph_mosque, "food" to R.drawable.ph_fork_knife,
)

@DrawableRes
fun fieldIcon(name: String): Int = fieldIcons[name] ?: R.drawable.ph_info
