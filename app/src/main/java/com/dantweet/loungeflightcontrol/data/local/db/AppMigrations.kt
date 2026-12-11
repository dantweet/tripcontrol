package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.domain.util.LegacyParticipantRow
import com.dantweet.loungeflightcontrol.domain.util.PersonLinkPlanner
import com.dantweet.loungeflightcontrol.domain.util.formatPersonName

// AJUSTE (ordenar cartões arrastando): posição do cartão na tela de Cartões. Os
// cartões existentes são numerados na ordem que a tela já mostrava — mais recente
// primeiro (createdAt DESC; empate pelo id) —, então nada muda de lugar ao atualizar.
val MIGRATION_43_44 = object : Migration(43, 44) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE `cards` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
        database.execSQL(
            "UPDATE `cards` SET `sortOrder` = (SELECT COUNT(*) FROM `cards` AS c2 " +
                "WHERE c2.`createdAt` > `cards`.`createdAt` " +
                "OR (c2.`createdAt` = `cards`.`createdAt` AND c2.`id` < `cards`.`id`))"
        )
    }
}

// AJUSTE (Portão de embarque): coluna nova e opcional — voos existentes ficam com
// null (a tela mostra "N/A"); nada mais na tabela muda.
val MIGRATION_42_43 = object : Migration(42, 43) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE `flights` ADD COLUMN `gate` TEXT")
    }
}

val MIGRATION_41_42 = object : Migration(41, 42) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (excluir cartão preserva o histórico): `utilizacoes.beneficioId` passa de
        // NOT NULL / ON DELETE CASCADE para anulável / ON DELETE SET NULL, e a tabela ganha a
        // identificação histórica do cartão e do benefício (programa). O SQLite não altera FK
        // no lugar: recria a tabela, copia e troca. Nenhuma utilização existente é descartada;
        // os campos históricos nascem preenchidos com o cadastro atual (nulos se o cartão ou o
        // programa já não existir).
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `utilizacoes_new` (" +
                "`id` TEXT NOT NULL, " +
                "`salaVipId` TEXT, " +
                "`beneficioId` TEXT, " +
                "`cardId` TEXT NOT NULL, " +
                "`programaId` TEXT NOT NULL, " +
                "`dataHora` INTEGER NOT NULL, " +
                "`acompanhantes` INTEGER NOT NULL, " +
                "`consumoTotal` INTEGER NOT NULL, " +
                "`numeroVoo` TEXT NOT NULL, " +
                "`observacoes` TEXT NOT NULL, " +
                "`cardNome` TEXT, " +
                "`cardBanco` TEXT, " +
                "`cardLast4` TEXT, " +
                "`programaNome` TEXT, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`salaVipId`) REFERENCES `salas_vip`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE SET NULL , " +
                "FOREIGN KEY(`beneficioId`) REFERENCES `beneficios`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        database.execSQL(
            "INSERT INTO utilizacoes_new " +
                "(id, salaVipId, beneficioId, cardId, programaId, dataHora, acompanhantes, consumoTotal, numeroVoo, observacoes, " +
                "cardNome, cardBanco, cardLast4, programaNome) " +
                "SELECT u.id, u.salaVipId, u.beneficioId, u.cardId, u.programaId, u.dataHora, u.acompanhantes, u.consumoTotal, " +
                "u.numeroVoo, u.observacoes, " +
                "(SELECT c.name FROM cards c WHERE c.id = u.cardId), " +
                "(SELECT c.bank FROM cards c WHERE c.id = u.cardId), " +
                "(SELECT c.last4 FROM cards c WHERE c.id = u.cardId), " +
                "(SELECT p.name FROM programs p WHERE p.id = u.programaId) " +
                "FROM utilizacoes u"
        )
        database.execSQL("DROP TABLE utilizacoes")
        database.execSQL("ALTER TABLE utilizacoes_new RENAME TO utilizacoes")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_salaVipId` ON `utilizacoes` (`salaVipId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_beneficioId` ON `utilizacoes` (`beneficioId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_cardId` ON `utilizacoes` (`cardId`)")
    }
}

val MIGRATION_40_41 = object : Migration(40, 41) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Cadastro Global de Pessoas): tabela nova `people` + coluna `personId`
        // (opcional) em `trip_participants`. O id de cada viajante de viagem (usado por
        // Despesas) NUNCA é alterado — só ganha o vínculo com a pessoa global. Roda
        // dentro da transação da própria migração do Room: ou tudo é aplicado, ou nada.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `people` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`isActive` INTEGER NOT NULL, `isOwner` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        database.execSQL("ALTER TABLE `trip_participants` ADD COLUMN `personId` TEXT")

        val rows = mutableListOf<LegacyParticipantRow>()
        database.query("SELECT `id`, `tripId`, `name`, `isOwner`, `createdAt` FROM `trip_participants`").use { cursor ->
            while (cursor.moveToNext()) {
                rows += LegacyParticipantRow(
                    id = cursor.getString(0),
                    tripId = cursor.getString(1),
                    name = cursor.getString(2),
                    isOwner = cursor.getInt(3) != 0,
                    createdAt = cursor.getLong(4)
                )
            }
        }

        // Nome do proprietário = o das linhas-proprietário (já espelha o nome de
        // Configurações; o DataStore não é acessível aqui). Sem viagens, nasce vazio e
        // o DatabaseSeeder o sincroniza com Configurações na abertura seguinte.
        val ownerRows = rows.filter { it.isOwner }.sortedBy { it.createdAt }
        val ownerName = formatPersonName(ownerRows.map { it.name }.firstOrNull { it.isNotBlank() }.orEmpty())
        val plan = PersonLinkPlanner.plan(rows, PersonEntity.OWNER_ID, ownerName)

        fun insertPerson(id: String, name: String, isOwner: Boolean, createdAt: Long) = database.execSQL(
            "INSERT INTO `people` (`id`, `name`, `isActive`, `isOwner`, `createdAt`) VALUES (?, ?, 1, ?, ?)",
            arrayOf<Any?>(id, name, if (isOwner) 1 else 0, createdAt)
        )
        insertPerson(PersonEntity.OWNER_ID, ownerName, true, ownerRows.firstOrNull()?.createdAt ?: System.currentTimeMillis())
        plan.newPeople.forEach { insertPerson(it.id, it.name, false, it.createdAt) }

        val nameByPersonId = plan.newPeople.associate { it.id to it.name } + (PersonEntity.OWNER_ID to ownerName)
        plan.personIdByRowId.forEach { (rowId, personId) ->
            if (personId != null) {
                database.execSQL(
                    "UPDATE `trip_participants` SET `personId` = ?, `name` = ? WHERE `id` = ?",
                    arrayOf<Any?>(personId, nameByPersonId.getValue(personId), rowId)
                )
            }
        }

        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_trip_participants_tripId_personId` " +
                "ON `trip_participants` (`tripId`, `personId`)"
        )
    }
}

val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (vínculo Voo → Despesas): mesma convenção já usada em
        // travel_lodging/travel_car_rental/travel_other_transport (MIGRATION_36_37)
        // — coluna nova, opcional (NULL por padrão), voos existentes continuam
        // carregando normalmente, sem nenhuma despesa vinculada.
        database.execSQL("ALTER TABLE `flights` ADD COLUMN `linkedExpenseId` TEXT")
    }
}

val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE 7 (separar despesa de status de acerto): coluna nova, com
        // default 0 (pendente) — parcelas de rateio já existentes continuam
        // carregando normalmente, nenhum pagamento é presumido.
        database.execSQL("ALTER TABLE `expense_shares` ADD COLUMN `isPaid` INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE 6: coluna nova, opcional (NULL por padrão) — despesas já
        // existentes continuam carregando normalmente, sem categoria definida.
        database.execSQL("ALTER TABLE `expenses` ADD COLUMN `category` TEXT")
    }
}

val MIGRATION_36_37 = object : Migration(36, 37) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (vínculo Valor Pago → Despesas): coluna nova, opcional (NULL por
        // padrão) — registros existentes continuam carregando normalmente, sem
        // nenhuma despesa vinculada.
        database.execSQL("ALTER TABLE `travel_lodging` ADD COLUMN `linkedExpenseId` TEXT")
        database.execSQL("ALTER TABLE `travel_car_rental` ADD COLUMN `linkedExpenseId` TEXT")
        database.execSQL("ALTER TABLE `travel_other_transport` ADD COLUMN `linkedExpenseId` TEXT")
    }
}

val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Valor Pago em Hospedagem/Aluguel de Carro/Outro Transporte +
        // Valor pago em dinheiro/milhas do Voo): colunas novas, todas opcionais
        // (NULL por padrão) — registros existentes continuam carregando
        // normalmente, sem nenhum desses valores.
        database.execSQL("ALTER TABLE `travel_lodging` ADD COLUMN `paidAmountMinor` INTEGER")
        database.execSQL("ALTER TABLE `travel_lodging` ADD COLUMN `paidCurrency` TEXT")
        database.execSQL("ALTER TABLE `travel_car_rental` ADD COLUMN `paidAmountMinor` INTEGER")
        database.execSQL("ALTER TABLE `travel_car_rental` ADD COLUMN `paidCurrency` TEXT")
        database.execSQL("ALTER TABLE `travel_other_transport` ADD COLUMN `paidAmountMinor` INTEGER")
        database.execSQL("ALTER TABLE `travel_other_transport` ADD COLUMN `paidCurrency` TEXT")
        database.execSQL("ALTER TABLE `travel_other_transport` ADD COLUMN `confirmationCode` TEXT")
        database.execSQL("ALTER TABLE `flights` ADD COLUMN `cashAmountMinor` INTEGER")
        database.execSQL("ALTER TABLE `flights` ADD COLUMN `cashCurrency` TEXT")
        database.execSQL("ALTER TABLE `flights` ADD COLUMN `milesAmount` INTEGER")
    }
}

val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Guia de Viagem por cidade): o Guia deixa de pertencer a uma
        // viagem (tripId) e passa a pertencer a um registro de cidade
        // (cityKey/cityName/cityState/cityCountryCode) — recriação completa
        // da tabela, sem migrar dados antigos (recurso ainda não lançado em
        // produção, por instrução explícita do produto).
        database.execSQL("DROP TABLE IF EXISTS `travel_guide_entries`")
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_guide_entries` (" +
                "`id` TEXT NOT NULL, " +
                "`cityKey` TEXT NOT NULL, " +
                "`cityName` TEXT NOT NULL, " +
                "`cityState` TEXT, " +
                "`cityCountryCode` TEXT, " +
                "`name` TEXT NOT NULL, " +
                "`category` TEXT, " +
                "`address` TEXT, " +
                "`contact` TEXT, " +
                "`phone` TEXT, " +
                "`notes` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_guide_entries_cityKey` ON `travel_guide_entries` (`cityKey`)")
    }
}

val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Guia de viagem — Cidade/Telefone): duas colunas novas,
        // opcionais (NULL por padrão) — registros existentes continuam
        // carregando normalmente, sem valor para nenhuma das duas.
        database.execSQL("ALTER TABLE `travel_guide_entries` ADD COLUMN `city` TEXT")
        database.execSQL("ALTER TABLE `travel_guide_entries` ADD COLUMN `phone` TEXT")
    }
}

val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Guia de viagem): tabela nova, aditiva — nenhuma tabela/coluna
        // existente é tocada. Sem FK para trip_participants (mesma razão de
        // expenses/settlements): um registro do guia nunca depende de um
        // viajante específico continuar existindo.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_guide_entries` (" +
                "`id` TEXT NOT NULL, " +
                "`tripId` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`category` TEXT, " +
                "`address` TEXT, " +
                "`contact` TEXT, " +
                "`notes` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`tripId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_guide_entries_tripId` ON `travel_guide_entries` (`tripId`)")
    }
}

val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Despesas): módulo inteiro é aditivo — nenhuma tabela/coluna
        // existente é tocada. participantId/paidByParticipantId nunca têm FK para
        // trip_participants (de propósito: um viajante removido preserva as
        // despesas antigas — ver kdoc de ExpenseEntity/ExpenseShareEntity).
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `expenses` (" +
                "`id` TEXT NOT NULL, " +
                "`tripId` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`currency` TEXT NOT NULL, " +
                "`date` TEXT NOT NULL, " +
                "`paidByParticipantId` TEXT NOT NULL, " +
                "`paidByName` TEXT NOT NULL, " +
                "`splitMode` TEXT NOT NULL DEFAULT 'EQUAL', " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`tripId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_tripId` ON `expenses` (`tripId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `expense_shares` (" +
                "`id` TEXT NOT NULL, " +
                "`expenseId` TEXT NOT NULL, " +
                "`participantId` TEXT NOT NULL, " +
                "`participantName` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`expenseId`) REFERENCES `expenses`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_shares_expenseId` ON `expense_shares` (`expenseId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `settlements` (" +
                "`id` TEXT NOT NULL, " +
                "`tripId` TEXT NOT NULL, " +
                "`currency` TEXT NOT NULL, " +
                "`fromParticipantId` TEXT NOT NULL, " +
                "`fromName` TEXT NOT NULL, " +
                "`toParticipantId` TEXT NOT NULL, " +
                "`toName` TEXT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`isPaid` INTEGER NOT NULL DEFAULT 0, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`tripId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_settlements_tripId` ON `settlements` (`tripId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `expense_closures` (" +
                "`tripId` TEXT NOT NULL, " +
                "`isClosed` INTEGER NOT NULL DEFAULT 0, " +
                "`closedAt` INTEGER, " +
                "PRIMARY KEY(`tripId`), " +
                "FOREIGN KEY(`tripId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
    }
}

val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE (Viajantes): viajante vinculado a uma viagem específica — nunca um
        // cadastro global de pessoas (ver TripParticipantEntity kdoc). Puramente
        // aditiva: nenhuma viagem/voo/hospedagem/transporte/locação existente é
        // tocado. O backfill do proprietário em viagens já existentes roda depois,
        // em DatabaseSeeder (precisa ler nomeUsuario do DataStore, indisponível
        // aqui em SQL puro) — idempotente, nunca duplica.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `trip_participants` (" +
                "`id` TEXT NOT NULL, " +
                "`tripId` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`isOwner` INTEGER NOT NULL DEFAULT 0, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`tripId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_participants_tripId` ON `trip_participants` (`tripId`)")
    }
}

val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // AJUSTE 3: structured state for the new "Cidade, Estado, País" Sala VIP
        // field, resolved against the `cities` table by DatabaseSeeder's
        // migrateSalaCidadeEstadoIfNeeded() — cidade/pais columns are untouched
        // here, only additive.
        database.execSQL("ALTER TABLE salas_vip ADD COLUMN estado TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Curated closed-set city reference table (IBGE + GeoNames, see cities.json) —
        // populated by DatabaseSeeder.seedCitiesIfNeeded(), not here, since it needs
        // the JSON asset. Immutable at runtime, so no isCustom/origin column.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `cities` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`city` TEXT NOT NULL, " +
                "`state` TEXT NOT NULL, " +
                "`country` TEXT NOT NULL, " +
                "`countryCode` TEXT NOT NULL, " +
                "`searchKey` TEXT NOT NULL)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_cities_searchKey` ON `cities` (`searchKey`)")

        // Structured location fields, additive and nullable: existing free-text
        // destinationCity/stateCountry (and city/stateCountry on the other two
        // tables) are untouched and keep working exactly as before. These new
        // columns are only populated when a location comes from the new city
        // picker (or from the one-time legacy-match pass in DatabaseSeeder) —
        // null means "unstructured legacy text" or "no city selected".
        database.execSQL("ALTER TABLE travels ADD COLUMN destinationState TEXT")
        database.execSQL("ALTER TABLE travels ADD COLUMN destinationCountryCode TEXT")
        database.execSQL("ALTER TABLE travel_destination ADD COLUMN state TEXT")
        database.execSQL("ALTER TABLE travel_destination ADD COLUMN countryCode TEXT")
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN state TEXT")
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN countryCode TEXT")
    }
}

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Origin of the record (STANDARD seed vs USER-created "Minhas Salas"). Every
        // existing row defaults to 0 (STANDARD) here; DatabaseSeeder backfills any
        // row not part of the bundled seed catalog to 1 (USER) on next app launch,
        // the same way MIGRATION_9_10's airlines seed used a one-time DataStore-gated
        // pass instead of a hardcoded ID list in raw SQL.
        database.execSQL("ALTER TABLE salas_vip ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Nacional/Internacional classification for the lounge filter — every existing
        // lounge (seeded or manually added) was Brazilian domestic before this catalog
        // expansion, so 'NACIONAL' is a correct default for all of them, not a guess.
        database.execSQL("ALTER TABLE salas_vip ADD COLUMN classificacao TEXT NOT NULL DEFAULT 'NACIONAL'")
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE flights ADD COLUMN seat TEXT DEFAULT NULL")
    }
}

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // `sala_programa` never had FK constraints (SQLite can't ALTER TABLE to add
        // one), so it's recreated from scratch here — dropping any pre-existing
        // orphaned rows (a sala or programa that no longer exists) defensively,
        // since those would otherwise violate the new constraints being added.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `sala_programa_new` (" +
                "`salaVipId` TEXT NOT NULL, " +
                "`programaId` TEXT NOT NULL, " +
                "PRIMARY KEY(`salaVipId`, `programaId`), " +
                "FOREIGN KEY(`salaVipId`) REFERENCES `salas_vip`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`programaId`) REFERENCES `programs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL(
            "INSERT INTO `sala_programa_new` (`salaVipId`, `programaId`) " +
                "SELECT `salaVipId`, `programaId` FROM `sala_programa` " +
                "WHERE `salaVipId` IN (SELECT `id` FROM `salas_vip`) " +
                "AND `programaId` IN (SELECT `id` FROM `programs`)"
        )
        database.execSQL("DROP TABLE `sala_programa`")
        database.execSQL("ALTER TABLE `sala_programa_new` RENAME TO `sala_programa`")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_sala_programa_salaVipId` ON `sala_programa` (`salaVipId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_sala_programa_programaId` ON `sala_programa` (`programaId`)")
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // "Meios Próprios" reuses travel_other_transport: category disambiguates
        // it ("OWN") from the pre-existing "Outro Transporte" rows ("OTHER",
        // the default for every record created before this column existed).
        database.execSQL("ALTER TABLE travel_other_transport ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
        database.execSQL("ALTER TABLE travel_other_transport ADD COLUMN notes TEXT DEFAULT NULL")
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Optional city/state-country for lodging, pre-filled from the trip's
        // primary destination on add — null for pre-existing records.
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN city TEXT DEFAULT NULL")
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN stateCountry TEXT DEFAULT NULL")
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Additional destinations for a trip, beyond its own destinationCity/
        // stateCountry (kept as "destination 1" for backward compatibility).
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_destination` (" +
                "`id` TEXT NOT NULL, " +
                "`travelId` TEXT NOT NULL, " +
                "`city` TEXT NOT NULL, " +
                "`stateCountry` TEXT, " +
                "`order` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`travelId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_destination_travelId` ON `travel_destination` (`travelId`)")
    }
}

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Optional arrival time for "Outros Transportes", same shape as the
        // flight's arrivalTimeLocal — null for pre-existing records.
        database.execSQL("ALTER TABLE travel_other_transport ADD COLUMN arrivalTime TEXT DEFAULT NULL")
    }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Optional arrival time (local to the destination airport) — filled by the
        // API lookup when available, or manually; null for pre-existing flights.
        database.execSQL("ALTER TABLE flights ADD COLUMN arrivalTimeLocal TEXT DEFAULT NULL")
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Shared suggestion history for free-text fields (city, lodging name, car
        // rental agency, other-transport company). PK (category, normalizedValue)
        // enforces dedupe at the schema level — see AutocompleteEntryEntity.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS autocomplete_entries (" +
                "category TEXT NOT NULL, " +
                "normalizedValue TEXT NOT NULL, " +
                "value TEXT NOT NULL, " +
                "updatedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(category, normalizedValue))"
        )
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Deleting a flight from "Meus Voos Ativos" must never erase it from a
        // trip's history — if the flight is linked to any travel, it's now hidden
        // from the active list instead of being deleted from `flights`.
        database.execSQL("ALTER TABLE flights ADD COLUMN hiddenFromActive INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Free-form trip categories (Trabalho/Lazer/Amigos/Casal/Sozinho), multi-select,
        // stored as a comma-separated list of TravelCategory enum names.
        database.execSQL("ALTER TABLE travels ADD COLUMN categories TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Lodging gains explicit check-in/check-out times (so the trip timeline can
        // sort chronologically by date+time instead of a synthetic start/end-of-day
        // key) and a free-text notes field.
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN checkInTime TEXT NOT NULL DEFAULT '12:00'")
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN checkOutTime TEXT NOT NULL DEFAULT '12:00'")
        database.execSQL("ALTER TABLE travel_lodging ADD COLUMN observations TEXT DEFAULT NULL")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // "Minhas Viagens": trip grouping for flights (linked, never duplicated),
        // other transports, lodgings and car rentals.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travels` (" +
                "`id` TEXT NOT NULL, " +
                "`name` TEXT, " +
                "`destinationCity` TEXT NOT NULL, " +
                "`stateCountry` TEXT, " +
                "`startDate` TEXT NOT NULL, " +
                "`endDate` TEXT NOT NULL, " +
                "`description` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )

        // Many-to-many link between travels and existing flights — flights are
        // never duplicated, only linked/unlinked.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_flight` (" +
                "`travelId` TEXT NOT NULL, " +
                "`flightId` TEXT NOT NULL, " +
                "PRIMARY KEY(`travelId`, `flightId`), " +
                "FOREIGN KEY(`travelId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`flightId`) REFERENCES `flights`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_flight_travelId` ON `travel_flight` (`travelId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_flight_flightId` ON `travel_flight` (`flightId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_other_transport` (" +
                "`id` TEXT NOT NULL, " +
                "`travelId` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, " +
                "`company` TEXT NOT NULL, " +
                "`origin` TEXT NOT NULL, " +
                "`destination` TEXT NOT NULL, " +
                "`locator` TEXT, " +
                "`date` TEXT NOT NULL, " +
                "`time` TEXT NOT NULL, " +
                "`directionType` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`travelId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_other_transport_travelId` ON `travel_other_transport` (`travelId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_lodging` (" +
                "`id` TEXT NOT NULL, " +
                "`travelId` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`checkInDate` TEXT NOT NULL, " +
                "`checkOutDate` TEXT NOT NULL, " +
                "`reservationCode` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`travelId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_lodging_travelId` ON `travel_lodging` (`travelId`)")

        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `travel_car_rental` (" +
                "`id` TEXT NOT NULL, " +
                "`travelId` TEXT NOT NULL, " +
                "`agency` TEXT NOT NULL, " +
                "`pickupDate` TEXT NOT NULL, " +
                "`pickupTime` TEXT NOT NULL, " +
                "`returnDate` TEXT NOT NULL, " +
                "`returnTime` TEXT NOT NULL, " +
                "`confirmationCode` TEXT, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`travelId`) REFERENCES `travels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_car_rental_travelId` ON `travel_car_rental` (`travelId`)")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // UTC offset (minutes) of the origin airport — used to schedule flight
        // alerts in the airport's timezone instead of the device's. NULL = legacy
        // flight or manual entry; scheduling falls back to the device timezone.
        database.execSQL("ALTER TABLE flights ADD COLUMN departureUtcOffsetMinutes INTEGER DEFAULT NULL")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // salaVipId: NOT NULL / ON DELETE NO ACTION → nullable / ON DELETE SET NULL.
        // SQLite cannot alter FKs in place: recreate the table, copy, swap.
        // CREATE statement must match Room's expected schema for v13 exactly.
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `utilizacoes_new` (" +
                "`id` TEXT NOT NULL, " +
                "`salaVipId` TEXT, " +
                "`beneficioId` TEXT NOT NULL, " +
                "`cardId` TEXT NOT NULL, " +
                "`programaId` TEXT NOT NULL, " +
                "`dataHora` INTEGER NOT NULL, " +
                "`acompanhantes` INTEGER NOT NULL, " +
                "`consumoTotal` INTEGER NOT NULL, " +
                "`numeroVoo` TEXT NOT NULL, " +
                "`observacoes` TEXT NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`salaVipId`) REFERENCES `salas_vip`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE SET NULL , " +
                "FOREIGN KEY(`beneficioId`) REFERENCES `beneficios`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        database.execSQL(
            "INSERT INTO utilizacoes_new " +
                "(id, salaVipId, beneficioId, cardId, programaId, dataHora, acompanhantes, consumoTotal, numeroVoo, observacoes) " +
                "SELECT id, salaVipId, beneficioId, cardId, programaId, dataHora, acompanhantes, consumoTotal, numeroVoo, observacoes " +
                "FROM utilizacoes"
        )
        database.execSQL("DROP TABLE utilizacoes")
        database.execSQL("ALTER TABLE utilizacoes_new RENAME TO utilizacoes")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_salaVipId` ON `utilizacoes` (`salaVipId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_beneficioId` ON `utilizacoes` (`beneficioId`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_utilizacoes_cardId` ON `utilizacoes` (`cardId`)")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Remove duplicate (salaVipId, tipo) pairs keeping the oldest row per pair
        database.execSQL(
            "DELETE FROM amenities WHERE id NOT IN (SELECT MIN(id) FROM amenities GROUP BY salaVipId, tipo)"
        )
        // Add unique index to enforce one amenity type per lounge (enables IGNORE inserts)
        database.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_amenities_salaVipId_tipo ON amenities(salaVipId, tipo)"
        )
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE salas_vip ADD COLUMN localizacaoFisica TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(database: SupportSQLiteDatabase) {
        val seedIds = listOf(
            "sala_vip_club_bsb",
            "11e5668c-b5a3-4c4f-b52a-d3600b720fc8",
            "sala_plaza_premium_lounge_gru",
            "b5931abc-7e98-4eba-b65b-ac8ea6949854",
            "ab38c73c-6e77-434d-af67-145b2a358a97",
            "fc3a4b6b-e430-41fb-b82e-9faf19caaf8e",
            "0b5583a2-f666-4042-95f5-3f0cba812d99",
            "12340a52-da16-4885-af30-cbe3712b1d05",
            "sala_advantage_vip_lounge_cnf"
        ).joinToString(",") { "'$it'" }
        // sala_programa has no cascade → delete explicitly first
        database.execSQL("DELETE FROM sala_programa WHERE salaVipId IN ($seedIds)")
        // amenities cascade on salas_vip delete, but explicit delete avoids FK ordering issues
        database.execSQL("DELETE FROM amenities WHERE salaVipId IN ($seedIds)")
        // utilizacoes FK is NO ACTION → delete referencing rows before parent
        database.execSQL("DELETE FROM utilizacoes WHERE salaVipId IN ($seedIds)")
        database.execSQL("DELETE FROM salas_vip WHERE id IN ($seedIds)")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE beneficios ADD COLUMN quantidadeAcessosVisitantes INTEGER DEFAULT NULL")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("INSERT OR IGNORE INTO programs (id,name,shortName,colorHex,observacoes) VALUES ('dragon_pass','Dragon Pass','DP','#1A1A2E','')")
        database.execSQL("INSERT OR IGNORE INTO sala_programa (salaVipId,programaId) VALUES ('sala_vip_club_bsb','dragon_pass')")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Belt-and-suspenders: fix URLs that are NULL or empty string for default airlines
        mapOf(
            "AD" to "https://www.voeazul.com.br/br/pt/home/azulwebcheckin",
            "G3" to "https://b2c.voegol.com.br/check-in/",
            "LA" to "https://www.latamairlines.com/br/pt/check-in",
            "AF" to "https://wwws.airfrance.com.br/check-in",
            "AA" to "https://www.aa.com.br/reservation/flightCheckInViewReservationsAccess.do?locale=pt_BR",
            "CM" to "https://www.copaair.com/pt-br/descubra-copa-airlines/experiencia-digital/web-checkin/",
            "TP" to "https://www.flytap.com/pt-br/informacoes-check-in#special-anchor-check-in"
        ).forEach { (iata, url) ->
            database.execSQL("UPDATE airlines SET checkinUrl = '$url' WHERE iata = '$iata' AND (checkinUrl IS NULL OR checkinUrl = '')")
        }
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Insert all default airlines (INSERT OR IGNORE — won't overwrite existing rows)
        listOf(
            "('AD','Azul Linhas Aéreas',72,72,0,1,'https://www.voeazul.com.br/br/pt/home/azulwebcheckin')",
            "('G3','Gol Linhas Aéreas',48,48,0,2,'https://b2c.voegol.com.br/check-in/')",
            "('LA','LATAM Airlines',48,48,0,3,'https://www.latamairlines.com/br/pt/check-in')",
            "('AF','Air France',30,30,0,4,'https://wwws.airfrance.com.br/check-in')",
            "('AA','American Airlines',24,24,0,5,'https://www.aa.com.br/reservation/flightCheckInViewReservationsAccess.do?locale=pt_BR')",
            "('CM','Copa Airlines',24,24,0,6,'https://www.copaair.com/pt-br/descubra-copa-airlines/experiencia-digital/web-checkin/')",
            "('TP','TAP Air Portugal',36,36,0,7,'https://www.flytap.com/pt-br/informacoes-check-in#special-anchor-check-in')"
        ).forEach { values ->
            database.execSQL("INSERT OR IGNORE INTO airlines (iata,name,checkinNacionalHours,checkinInternacionalHours,isCustom,sortOrder,checkinUrl) VALUES $values")
        }
        // Fix check-in URLs for existing airlines that have NULL (pre-v5 installs)
        mapOf(
            "AD" to "https://www.voeazul.com.br/br/pt/home/azulwebcheckin",
            "G3" to "https://b2c.voegol.com.br/check-in/",
            "LA" to "https://www.latamairlines.com/br/pt/check-in",
            "AF" to "https://wwws.airfrance.com.br/check-in",
            "AA" to "https://www.aa.com.br/reservation/flightCheckInViewReservationsAccess.do?locale=pt_BR",
            "CM" to "https://www.copaair.com/pt-br/descubra-copa-airlines/experiencia-digital/web-checkin/",
            "TP" to "https://www.flytap.com/pt-br/informacoes-check-in#special-anchor-check-in"
        ).forEach { (iata, url) ->
            database.execSQL("UPDATE airlines SET checkinUrl = '$url' WHERE iata = '$iata' AND checkinUrl IS NULL")
        }
        // Fix sort orders for default airlines that still have the migration default of 999
        mapOf("AD" to 1, "G3" to 2, "LA" to 3, "AF" to 4, "AA" to 5, "CM" to 6, "TP" to 7)
            .forEach { (iata, order) ->
                database.execSQL("UPDATE airlines SET sortOrder = $order WHERE iata = '$iata' AND sortOrder = 999")
            }
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE airlines ADD COLUMN checkinUrl TEXT")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE airlines ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 999")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE flights ADD COLUMN locator TEXT")
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """CREATE TABLE IF NOT EXISTS `airlines` (
                `iata` TEXT NOT NULL PRIMARY KEY,
                `name` TEXT NOT NULL,
                `checkinNacionalHours` INTEGER NOT NULL,
                `checkinInternacionalHours` INTEGER NOT NULL,
                `isCustom` INTEGER NOT NULL DEFAULT 0
            )"""
        )
        database.execSQL(
            """CREATE TABLE IF NOT EXISTS `flights` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `airlineIata` TEXT NOT NULL,
                `flightNumber` TEXT NOT NULL,
                `date` TEXT NOT NULL,
                `originIata` TEXT NOT NULL,
                `destinationIata` TEXT NOT NULL,
                `departureTimeLocal` TEXT NOT NULL,
                `isInternational` INTEGER NOT NULL DEFAULT 0,
                `flightType` TEXT NOT NULL DEFAULT 'IDA',
                `createdAt` INTEGER NOT NULL
            )"""
        )
    }
}

// AJUSTE (Estatísticas para nerds): array nomeado, mesma lista e ordem já
// passadas a `Room.databaseBuilder().addMigrations()` em AppModule.kt — extraído
// para que `ALL_MIGRATIONS.size` seja a contagem real de migrações definidas no
// código (nunca quantas de fato rodaram neste dispositivo), sem duplicar a
// lista como um número fixo em outro lugar.
val ALL_MIGRATIONS = arrayOf(
    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
    MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20,
    MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30,
    MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33, MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36, MIGRATION_36_37, MIGRATION_37_38, MIGRATION_38_39, MIGRATION_39_40,
    MIGRATION_40_41, MIGRATION_41_42, MIGRATION_42_43, MIGRATION_43_44
)
