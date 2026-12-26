package kz.student.muzkatalog.work

import java.util.concurrent.TimeUnit

/** Іздеу кэші неше күн сақталады. */
const val CACHE_MAX_AGE_DAYS = 7L

/**
 * Осы уақыттан бұрын сақталған кэш ескі саналады.
 * Android-қа тәуелсіз бөлек функция, сондықтан жай JVM тестінде тексеріледі.
 */
fun cacheCutoff(now: Long): Long = now - TimeUnit.DAYS.toMillis(CACHE_MAX_AGE_DAYS)
