package com.pharmacare.app.common

/**
 * Global switches shared by both of us.
 *
 * USE_MOCKS = true  -> the app uses the fake repositories with sample data
 *                      (no Firebase and no database needed).
 * USE_MOCKS = false -> the real repositories are plugged in (see ServiceLocator).
 */
object Config {
    const val USE_MOCKS: Boolean = false

    /** How long a reserved order is held for the patient. */
    const val RESERVATION_HOLD_HOURS: Long = 2L

    /** Default "remind me X minutes before the dose". */
    const val DEFAULT_REMINDER_LEAD_MINUTES: Int = 5
}
