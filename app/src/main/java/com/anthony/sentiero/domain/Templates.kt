// Domain rule: which packing items a new hike starts with. It lives in the domain layer
// because it is a pure decision (kind of hike and difficulty in, list out) with no storage or UI
// involved, so it is easy to explain and to unit-test. The winter list follows the US National Park
// Service's winter essentials, the overnight list the Appalachian Trail Conservancy's checklist (README).
package com.anthony.sentiero.domain

/** The starting lists offered on the New hike form (2.29). */
enum class StartingList { DAY_HIKE, WINTER, OVERNIGHT }

private val DAY_HIKE = listOf(
    "Water (2 L)", "Snacks", "Trail shoes", "Sun hat", "Sunglasses",
    "First-aid kit", "Phone + power bank", "ID + cash", "Small backpack", "Trash bag",
)

// Snow and cold: boots and a warm hat replace the trail shoes and the sun hat.
private val WINTER = listOf(
    "Water (2 L)", "Snacks", "Waterproof boots", "Gaiters", "Microspikes", "Waterproof jacket",
    "Fleece or down jacket", "Warm hat", "Gloves", "Spare dry clothes", "Sunglasses", "Sunscreen",
    "Headlamp", "Whistle", "Map (paper or offline)",
    "First-aid kit", "Phone + power bank", "ID + cash", "Small backpack", "Trash bag",
)

// One night in a tent: shelter, sleep and cooking come first, because they fill the backpack.
private val OVERNIGHT = listOf(
    "Tent", "Sleeping bag", "Sleeping pad", "Stove + fuel", "Lighter", "Pot + spoon",
    "Dinner + breakfast", "Snacks", "Water (2 L)", "Water filter", "Headlamp", "Trail shoes",
    "Rain jacket", "Fleece or down jacket", "Spare clothes + socks", "Sun hat", "Sunglasses",
    "Toiletries + medicine", "Toilet paper + trowel", "Map (paper or offline)",
    "First-aid kit", "Phone + power bank", "ID + cash", "Large backpack", "Trash bag",
)

/**
 * The chosen list, then what the difficulty adds. distinct() drops an extra the list already has
 * (the Headlamp). Day hike: Easy = 10 items, Moderate = 12, Hard = 14. This order is the order on screen.
 */
fun templateFor(difficulty: Difficulty, list: StartingList = StartingList.DAY_HIKE): List<String> {
    val items = when (list) {
        StartingList.DAY_HIKE -> DAY_HIKE
        StartingList.WINTER -> WINTER
        StartingList.OVERNIGHT -> OVERNIGHT
    }
    val extras = when (difficulty) {
        Difficulty.EASY -> emptyList()
        Difficulty.MODERATE -> listOf("Lunch", "Extra layer")
        Difficulty.HARD -> listOf("Lunch", "Extra layer", "Headlamp", "Trekking poles")
    }
    return (items + extras).distinct()
}
