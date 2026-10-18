package com.dantweet.minigameflight

/**
 * Integration shim (AJUSTE 3 — FlightRunner): GameScreen.kt references the
 * unqualified `R.raw.airplane` / `R.raw.explosion`, as it originally did
 * inside its own standalone Gradle module (its own generated `R` in this
 * same package). Since the game's sources are now compiled as part of the
 * single `app` module (namespace com.dantweet.loungeflightcontrol), there is
 * no generated `R` class in this package — this object mirrors just the two
 * raw resource ids the game actually uses, forwarding to the app's real R
 * class, so GameScreen.kt compiles completely unmodified. Not part of the
 * game itself — pure integration code.
 */
object R {
    object raw {
        val airplane = com.dantweet.loungeflightcontrol.R.raw.airplane
        val explosion = com.dantweet.loungeflightcontrol.R.raw.explosion
    }
}
