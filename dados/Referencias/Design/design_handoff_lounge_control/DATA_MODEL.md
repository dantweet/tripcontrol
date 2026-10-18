# Data Model & Business Logic — Lounge Control

## Storage Architecture
- **Primary store:** Room (SQLite) — all user data persisted locally
- **No remote API** in v1 — fully offline app
- **Backup (v2):** Export/import via JSON file; Google Drive integration planned
- **Preferences:** DataStore (Jetpack) for theme, accent colour, onboarding state

---

## Domain Models

### Card
```kotlin
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val id: String,           // UUID
    val name: String,                     // "Personnalité Visa Infinite"
    val bank: String,                     // "Itaú"
    val network: String,                  // "Visa" | "Mastercard" | "Amex" | "Elo"
    val last4: String,                    // "4821"
    val gradientStart: String,            // hex, e.g. "#12213A"
    val gradientEnd: String,              // hex, e.g. "#1D3460"
    val accentColor: String,              // hex, decorative accent on card visual
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// Junction table: cards ↔ programs
@Entity(tableName = "card_programs",
    primaryKeys = ["cardId", "programId"],
    foreignKeys = [
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = CASCADE),
        ForeignKey(entity = ProgramEntity::class, parentColumns = ["id"], childColumns = ["programId"])
    ])
data class CardProgramCrossRef(
    val cardId: String,
    val programId: String
)
```

### AccessQuota
```kotlin
@Entity(tableName = "access_quotas",
    foreignKeys = [ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"], onDelete = CASCADE)])
data class AccessQuotaEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val programId: String,               // which program this quota applies to
    val periodType: String,              // "annual" | "monthly" | "unlimited"
    val periodStart: Long,               // epoch millis — period reset date
    val totalAllowed: Int?,              // null = unlimited
    val usedCount: Int = 0,
    val guestAllowed: Int = 0,           // companion accesses per visit
    val guestUsed: Int = 0
)
```

### Program
```kotlin
@Entity(tableName = "programs")
data class ProgramEntity(
    @PrimaryKey val id: String,          // "priority_pass" | "loungekey" | "visa_companion" | etc.
    val name: String,                    // "Priority Pass"
    val shortName: String,               // "PP"
    val colorHex: String,               // decorative color
    val iconName: String,               // Material Symbol name
    val website: String = ""
)
```

Seed programs (insert on first run):
| id | name | short | color |
|---|---|---|---|
| `priority_pass` | Priority Pass | PP | `#1B4F8A` |
| `visa_companion` | Visa Airport Companion | VAC | `#1A3E6B` |
| `loungekey` | LoungeKey | LK | `#3A3A3A` |
| `centurion` | Centurion Network | CX | `#5A4A1A` |
| `dragonpass` | DragonPass | DP | `#8B2020` |
| `bradesco_lounge` | Bradesco Lounge | BL | `#CC0000` |
| `mc_airport` | MC Airport Experiences | MC | `#2A2A2A` |

### Lounge
```kotlin
@Entity(tableName = "lounges")
data class LoungeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val airportCode: String,             // IATA 3-letter, e.g. "GRU"
    val airportFullName: String,
    val terminal: String,
    val city: String,
    val country: String,
    val hours: String,                   // "24 horas" or "05:00 – 23:00"
    val location: String,               // human-readable location within airport
    val guestPolicy: String,            // "2 acompanhantes"
    val accessRules: String,            // full text rules
    val rating: Float,
    val isFavorite: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val imageUrl: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)

// Junction: lounges ↔ programs
@Entity(tableName = "lounge_programs",
    primaryKeys = ["loungeId", "programId"])
data class LoungeProgramCrossRef(
    val loungeId: String,
    val programId: String
)

// Amenities (1-to-many)
@Entity(tableName = "amenities",
    foreignKeys = [ForeignKey(entity = LoungeEntity::class, parentColumns = ["id"], childColumns = ["loungeId"], onDelete = CASCADE)])
data class AmenityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loungeId: String,
    val type: String  // "wifi"|"food"|"bar"|"shower"|"quiet"|"spa"|"business"|"sleeping"
)
```

### History Entry
```kotlin
@Entity(tableName = "history",
    foreignKeys = [
        ForeignKey(entity = LoungeEntity::class, parentColumns = ["id"], childColumns = ["loungeId"]),
        ForeignKey(entity = CardEntity::class, parentColumns = ["id"], childColumns = ["cardId"])
    ])
data class HistoryEntity(
    @PrimaryKey val id: String,
    val loungeId: String,
    val cardId: String,
    val programId: String,
    val visitDate: Long,                 // epoch millis
    val flightNumber: String = "",
    val guestCount: Int = 0,
    val durationMinutes: Int = 0,
    val notes: String = ""
)
```

### Trip (local only, no Room entity needed in v1)
```kotlin
data class Trip(
    val id: String,
    val originIata: String,
    val destinationIata: String,
    val originCity: String,
    val destinationCity: String,
    val departureDate: LocalDate,
    val departureTime: LocalTime,
    val flightNumber: String,
    val terminal: String,
    val gate: String
)
// Store as JSON in DataStore preferences
```

---

## DAOs

### CardDao
```kotlin
@Dao interface CardDao {
    @Transaction @Query("SELECT * FROM cards WHERE isActive = 1 ORDER BY createdAt ASC")
    fun getAllCardsWithPrograms(): Flow<List<CardWithPrograms>>

    @Insert(onConflict = REPLACE) suspend fun insertCard(card: CardEntity)
    @Update suspend fun updateCard(card: CardEntity)
    @Delete suspend fun deleteCard(card: CardEntity)
    @Insert(onConflict = REPLACE) suspend fun insertCardProgram(ref: CardProgramCrossRef)
    @Delete suspend fun removeCardProgram(ref: CardProgramCrossRef)
}

data class CardWithPrograms(
    @Embedded val card: CardEntity,
    @Relation(parentColumn = "id", entityColumn = "id",
        associateBy = Junction(CardProgramCrossRef::class, parentColumn = "cardId", entityColumn = "programId"))
    val programs: List<ProgramEntity>
)
```

### AccessQuotaDao
```kotlin
@Dao interface AccessQuotaDao {
    @Query("SELECT * FROM access_quotas WHERE cardId = :cardId")
    fun getQuotasForCard(cardId: String): Flow<List<AccessQuotaEntity>>

    @Query("SELECT * FROM access_quotas WHERE cardId = :cardId AND programId = :programId")
    suspend fun getQuota(cardId: String, programId: String): AccessQuotaEntity?

    @Insert(onConflict = REPLACE) suspend fun upsertQuota(quota: AccessQuotaEntity)
    @Query("UPDATE access_quotas SET usedCount = usedCount + 1 WHERE cardId = :cardId AND programId = :programId")
    suspend fun incrementUsed(cardId: String, programId: String)
}
```

### LoungeDao
```kotlin
@Dao interface LoungeDao {
    @Transaction @Query("SELECT * FROM lounges ORDER BY isFavorite DESC, name ASC")
    fun getAllLoungesWithDetails(): Flow<List<LoungeWithDetails>>

    @Transaction @Query("SELECT * FROM lounges WHERE isFavorite = 1")
    fun getFavouriteLounges(): Flow<List<LoungeWithDetails>>

    @Query("SELECT * FROM lounges WHERE airportCode = :iata")
    fun getLoungesByAirport(iata: String): Flow<List<LoungeEntity>>

    @Query("UPDATE lounges SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavourite(id: String, fav: Boolean)

    @Insert(onConflict = REPLACE) suspend fun insertLounge(lounge: LoungeEntity)
}

data class LoungeWithDetails(
    @Embedded val lounge: LoungeEntity,
    @Relation(parentColumn = "id", entityColumn = "loungeId") val amenities: List<AmenityEntity>,
    @Relation(parentColumn = "id", entityColumn = "id",
        associateBy = Junction(LoungeProgramCrossRef::class, parentColumn = "loungeId", entityColumn = "programId"))
    val programs: List<ProgramEntity>
)
```

### HistoryDao
```kotlin
@Dao interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitDate DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Insert suspend fun insertEntry(entry: HistoryEntity)
    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteEntry(id: String)
}
```

---

## Business Logic

### AccessChecker
Core logic: given a lounge and a user's cards, determine which cards grant access.

```kotlin
object AccessChecker {
    /**
     * Returns a list of (card, quota) pairs that can access the given lounge.
     * A card grants access if:
     *  1. The card has at least one program that the lounge accepts
     *  2. The quota for that program either has remaining accesses (total - used > 0)
     *     or is unlimited (totalAllowed == null)
     */
    fun getAccessOptions(
        lounge: LoungeWithDetails,
        cards: List<CardWithPrograms>,
        quotas: Map<String, List<AccessQuotaEntity>>  // cardId → quotas
    ): List<AccessOption> {
        val loungeProgIds = lounge.programs.map { it.id }.toSet()
        return cards.flatMap { cardWithProgs ->
            cardWithProgs.programs
                .filter { it.id in loungeProgIds }
                .mapNotNull { program ->
                    val quota = quotas[cardWithProgs.card.id]
                        ?.firstOrNull { it.programId == program.id }
                    if (quota == null || quota.totalAllowed == null || 
                        (quota.totalAllowed - quota.usedCount) > 0) {
                        AccessOption(
                            card = cardWithProgs.card,
                            program = program,
                            quota = quota,
                            remaining = quota?.let { it.totalAllowed?.minus(it.usedCount) }
                        )
                    } else null
                }
        }
    }
}

data class AccessOption(
    val card: CardEntity,
    val program: ProgramEntity,
    val quota: AccessQuotaEntity?,
    val remaining: Int?  // null = unlimited
)
```

### Access Recording
When user confirms a lounge visit:
```kotlin
suspend fun recordVisit(
    loungeId: String,
    cardId: String,
    programId: String,
    flightNumber: String,
    guestCount: Int
) {
    // 1. Insert history entry
    historyDao.insertEntry(HistoryEntity(
        id = UUID.randomUUID().toString(),
        loungeId = loungeId, cardId = cardId, programId = programId,
        visitDate = System.currentTimeMillis(),
        flightNumber = flightNumber, guestCount = guestCount
    ))
    // 2. Increment quota usage
    quotaDao.incrementUsed(cardId, programId)
    // 3. Increment guest quota if applicable
    if (guestCount > 0) {
        // update guestUsed in quota
    }
}
```

### Quota Reset Logic
Annual quotas reset on `periodStart` anniversary:
```kotlin
fun isQuotaExpired(quota: AccessQuotaEntity): Boolean {
    if (quota.periodType == "unlimited") return false
    val now = System.currentTimeMillis()
    val periodMs = when (quota.periodType) {
        "annual"  -> 365L * 24 * 60 * 60 * 1000
        "monthly" -> 30L  * 24 * 60 * 60 * 1000
        else      -> return false
    }
    return now > (quota.periodStart + periodMs)
}
// Call resetIfExpired() in repository init / ViewModel init
```

---

## Search & Filter Logic

### Lounge search (LoungesViewModel)
```kotlin
data class LoungesUiState(
    val query: String = "",
    val filter: LoungeFilter = LoungeFilter.ALL,
    val lounges: List<LoungeWithDetails> = emptyList()
) {
    val visible get() = lounges.filter { lwd ->
        val matchQ = query.isBlank() ||
            lwd.lounge.name.contains(query, ignoreCase = true) ||
            lwd.lounge.airportCode.contains(query, ignoreCase = true) ||
            lwd.lounge.city.contains(query, ignoreCase = true)
        val matchF = when (filter) {
            LoungeFilter.ALL      -> true
            LoungeFilter.FAVORITES -> lwd.lounge.isFavorite
            is LoungeFilter.Airport -> lwd.lounge.airportCode == filter.iata
        }
        matchQ && matchF
    }
}

sealed class LoungeFilter {
    object ALL : LoungeFilter()
    object FAVORITES : LoungeFilter()
    data class Airport(val iata: String) : LoungeFilter()
}
```

---

## DataStore Keys (Preferences)
```kotlin
object PrefsKeys {
    val THEME_DARK   = booleanPreferencesKey("theme_dark")       // default true
    val ACCENT_COLOR = stringPreferencesKey("accent_color")      // hex, default #4A94D0
    val NEXT_TRIP    = stringPreferencesKey("next_trip_json")    // serialised Trip JSON
    val ONBOARDED    = booleanPreferencesKey("onboarded")
}
```

---

## Mock Seed Data
See `prototype/lc-data.js` for the complete seed dataset. On first app launch (when DB is empty), insert this data from a bundled JSON asset (`assets/seed_data.json`) so the app opens with realistic content.

Seed includes:
- 3 credit cards (Itaú Personnalité Visa Infinite, Bradesco Mastercard Black, Amex Platinum)
- 4 programs (Priority Pass, Visa Airport Companion, LoungeKey, Centurion)
- 5 lounges across GRU, MIA, LHR, GIG
- 4 history entries
- 1 upcoming trip (GRU → MIA)
