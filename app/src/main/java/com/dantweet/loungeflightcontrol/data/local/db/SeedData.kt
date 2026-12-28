package com.dantweet.loungeflightcontrol.data.local.db

import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity

object SeedData {

    // Bump this when a new lounges_seed.json is shipped to trigger incremental import.
    // 1 = original 32 Brazilian lounges; 2 = classification field (Nacional/Internacional)
    // added to all 32 + up to 31 new international lounges appended; 3 = accepted
    // programs resynced against the audited Dados/Salas_VIP_Atualizadas.xlsx (also
    // switched seedLoungesIfNeeded from insert-if-missing to a full sync of standard
    // lounges' base fields + program/amenity cross-refs); 4 = re-audited catalog
    // expanded from 63 to 106 lounges (Dados/Salas_VIP_Atualizadas.xlsx, 105-row
    // version) — several former single entries split into terminal-differentiated
    // ones (ids reused for the closest matching variant, see CHANGELOG); 5 = forces
    // a full resync on installs that ran v4 non-atomically (some lounges could end
    // up with base fields inserted but zero program/amenity cross-refs if the sync
    // was interrupted mid-way) — seedLoungesIfNeeded is now transactional; 6 = 11
    // new international lounges (Dados/Salas_VIP_Nomad_AmexGLC.xlsx): 1 Nomad
    // Lounge (GRU, Nomad Pass) + 10 Centurion Lounge/Sidecar (JFK/LAX/SFO/DFW/
    // LAS/MIA/SEA/LHR/HKG/EZE, all American Express Global Lounge Collection); 7 =
    // new standard lounge "BRT Lounge Porto Seguro" (BPS, Priority Pass/Lounge
    // Key/Dragon Pass); 8 = W Premium Lounge Recife - Frevo (terminal/localização
    // atualizados, ganhou Bar/Café) and W Premium Lounge Recife - São João
    // (ganhou Bar/Café, perdeu Trabalho); 11 = Rodada 04: 8 new lounges
    // (Nubank Ultravioleta GRU T3, Inter FOR, Casa BB GRU T3, W Premium Congonhas,
    // Pedra Preta Itaú GRU T3, Harmony SDU, Zenith SJP, Amaní SSA); 12 = Rodada 05:
    // every W Premium Lounge dropped Priority Pass/LoungeKey (Dragon Pass only;
    // the 4 that also take Amex Global Lounge Collection keep it); 13 = Rodada 06:
    // no catalog change — forces one re-sync to undo programs a backup restore
    // had put back on standard lounges (restore no longer does that); 14 = Rodada 07
    // (v4.0.0): audited catalog — 127 lounges revised (hours, location, terminal,
    // amenities, programs; 15 W Premium take Priority Pass again) + 137 new ones
    // (37 Brazil, 100 abroad) = 264. Every previous ID kept.
    // (v4.1.0): +11 Brazilian lounges from spreadsheet 07 (Rodada 13) = 275.
    const val CURRENT_LOUNGE_SEED_VERSION = 15

    // Bump when a new cities.json is shipped so DatabaseSeeder re-runs the
    // (append-only) import. 1 = initial catalog (IBGE + GeoNames, ~26,829 cities).
    // 2 = +22 cidades do Paraguai (26,851 no total).
    const val CURRENT_CITIES_SEED_VERSION = 2

    // Bump when `airlines` below gains new entries, so DatabaseSeeder re-runs an
    // append-only insert (existing rows/customizations are never touched — see
    // DatabaseSeeder.seedAirlinesIfNeeded). 1 = original 7; 2 = expanded to the
    // 31-airline "Cias Aereas.xlsx" list; 3 = added TAAG Angola Airlines (DT) —
    // some installs already had airlinesSeedVersion == 3 stored BEFORE this
    // entry existed (pre-existing/real device state, not a fresh install), so
    // the gate never re-ran for them and TAAG never got inserted; 4 forces one
    // more append-only pass to reach exactly those installs.
    const val CURRENT_AIRLINE_SEED_VERSION = 4

    // Bump when a default program's name/shortName changes in `programs` below, so
    // DatabaseSeeder syncs already-onboarded installs — see
    // DatabaseSeeder.seedProgramsIfNeeded(). 1 = AGL renamed "American Express
    // Global Lounge Collection" -> "Amex Lounge" / AMX (id unchanged). 2 = Rodada 04:
    // four new default programs (Nubank Lounge, Inter, Banco do Brasil, Itaú) —
    // the sync now also inserts default programs missing from an existing install.
    const val CURRENT_PROGRAM_SEED_VERSION = 2

    const val PP = "priority_pass"
    const val LK = "loungekey"
    const val BL = "bradesco_lounge"
    const val DP = "dragon_pass"
    const val BRB = "brb_lounge"
    const val AGL = "amex_global_lounge_collection"
    const val NP = "nomad_pass"
    const val NU = "nubank_lounge"
    const val INTER = "inter"
    const val BB = "banco_do_brasil"
    const val ITAU = "itau"

    val DEFAULT_PROGRAM_IDS: Set<String> get() = programs.map { it.id }.toSet()

    val programs = listOf(
        ProgramEntity(BL, "Bradesco Lounge", "BL", "#CC0000"),
        ProgramEntity(PP, "Priority Pass", "PP", "#1B4F8A"),
        ProgramEntity(LK, "Lounge Key", "LK", "#3A3A3A"),
        ProgramEntity(DP, "Dragon Pass", "DP", "#1A1A2E"),
        ProgramEntity(BRB, "BRB Lounge", "BRB", "#000000"),
        ProgramEntity(AGL, "Amex Lounge", "AMX", "#006FC9"),
        ProgramEntity(NP, "Nomad Pass", "NP", "#FFD400"),
        ProgramEntity(NU, "Nubank Lounge", "NU", "#820AD1"),
        ProgramEntity(INTER, "Inter", "IN", "#FF7A00"),
        ProgramEntity(BB, "Banco do Brasil", "BB", "#F9DD16"),
        ProgramEntity(ITAU, "Itaú", "IT", "#EC7000")
    )

    // Ordem/dados exatos de "Cias Aereas.xlsx" — ordem física das linhas da
    // planilha, não a coluna "#". sortOrder aqui só vale para instalações novas;
    // instalações existentes preservam o sortOrder que já tinham (ver DatabaseSeeder).
    val airlines = listOf(
        AirlineEntity("AD", "Azul", 72, 72, sortOrder = 1, checkinUrl = "https://www.voeazul.com.br/br/pt/home/azulwebcheckin"),
        AirlineEntity("G3", "GOL", 48, 48, sortOrder = 2, checkinUrl = "https://b2c.voegol.com.br/check-in/"),
        AirlineEntity("LA", "LATAM Airlines", 48, 48, sortOrder = 3, checkinUrl = "https://www.latamairlines.com/br/pt/check-in"),
        AirlineEntity("TP", "TAP Air Portugal", 36, 36, sortOrder = 4, checkinUrl = "https://www.flytap.com/pt-br/informacoes-check-in#special-anchor-check-in"),
        AirlineEntity("CM", "Copa Airlines", 24, 24, sortOrder = 5, checkinUrl = "https://www.copaair.com/pt-br/descubra-copa-airlines/experiencia-digital/web-checkin/"),
        AirlineEntity("AA", "American Airlines", 24, 24, sortOrder = 6, checkinUrl = "https://www.aa.com.br/reservation/flightCheckInViewReservationsAccess.do"),
        AirlineEntity("AF", "Air France", 30, 30, sortOrder = 7, checkinUrl = "https://wwws.airfrance.com.br/check-in"),
        AirlineEntity("AR", "Aerolíneas Argentinas", 24, 24, sortOrder = 8, checkinUrl = "https://checkin.aerolineas.com.ar/dx/ARCI/#/check-in"),
        AirlineEntity("UA", "United Airlines", 24, 24, sortOrder = 9, checkinUrl = "https://www.united.com/checkin"),
        AirlineEntity("AV", "Avianca", 48, 48, sortOrder = 10, checkinUrl = "https://checkinnew.avianca.com/Check-In"),
        AirlineEntity("DL", "Delta Air Lines", 24, 24, sortOrder = 11, checkinUrl = "https://www.delta.com/PCCOciWeb/app/index.html#/landing"),
        AirlineEntity("JA", "JetSMART", 72, 72, sortOrder = 12, checkinUrl = "https://jetsmart.com/us/en/minisitios/checkin"),
        AirlineEntity("H2", "SKY Airline", 48, 48, sortOrder = 13, checkinUrl = "https://check-in.skyairline.com/"),
        AirlineEntity("KL", "KLM", 30, 30, sortOrder = 14, checkinUrl = "https://www.klm.com/check-in"),
        AirlineEntity("QR", "Qatar Airways", 48, 48, sortOrder = 15, checkinUrl = "https://www.qatarairways.com/en/services-checking-in.html"),
        AirlineEntity("EK", "Emirates", 48, 48, sortOrder = 16, checkinUrl = "https://www.emirates.com/english/manage-booking/online-check-in/"),
        AirlineEntity("IB", "Iberia", 24, 24, sortOrder = 17, checkinUrl = "https://www.iberia.com/us/online-checkin/?language=en#!/ibcose"),
        AirlineEntity("AC", "Air Canada", 24, 24, sortOrder = 18, checkinUrl = "https://www.aircanada.com/home/ca/en/aco/checkin"),
        AirlineEntity("TK", "Turkish Airlines", 24, 24, sortOrder = 19, checkinUrl = "https://www.turkishairlines.com/en-us/flights/manage-booking/index.html"),
        AirlineEntity("LH", "Lufthansa", 30, 30, sortOrder = 20, checkinUrl = "https://www.lufthansa.com/us/en/online-check-in"),
        AirlineEntity("AZ", "ITA Airways", 48, 48, sortOrder = 21, checkinUrl = "https://www.ita-airways.com/us/en/manage-my-bookings/manage/check-in"),
        AirlineEntity("BA", "British Airways", 24, 24, sortOrder = 22, checkinUrl = "https://www.britishairways.com/travel/olcilandingpageauthreq/public/"),
        AirlineEntity("UX", "Air Europa", 48, 48, sortOrder = 23, checkinUrl = "https://www.aireuropa.com/br/br/mytrips/checkin"),
        AirlineEntity("AM", "Aeroméxico", 48, 24, sortOrder = 24, checkinUrl = "https://www.aeromexico.com/es-mx/check-in"),
        AirlineEntity("FO", "Flybondi", 48, 48, sortOrder = 25, checkinUrl = "https://reserva.flybondi.com/booking/widget?carrier=fo&module=webcheckin"),
        AirlineEntity("DM", "Arajet", 48, 48, sortOrder = 26, checkinUrl = "https://www.arajet.com/en-us/checkin:search"),
        AirlineEntity("ET", "Ethiopian Airlines", 48, 48, sortOrder = 27, checkinUrl = "https://www.ethiopianairlines.com/book/check-in/web-check-in"),
        AirlineEntity("LX", "Swiss Int. Air Lines", 23, 23, sortOrder = 28, checkinUrl = "https://www.swiss.com/us/en/fly/check-in/online-check-in"),
        AirlineEntity("AT", "Royal Air Maroc", 48, 48, sortOrder = 29, checkinUrl = "https://www.royalairmaroc.com/cn-en/booking/online-check-in"),
        AirlineEntity("SA", "South African Airways", 24, 24, sortOrder = 30, checkinUrl = "https://www.flysaa.com/manage-fly/manage/check-in"),
        AirlineEntity("FR", "Ryanair", 24, 24, sortOrder = 31, checkinUrl = "https://www.ryanair.com/pt/pt/lp/check-in"),
        AirlineEntity("DT", "TAAG Angola Airlines", 24, 36, sortOrder = 32, checkinUrl = "https://digital.flytaag.com/ssci/identification?lang=en-GB")
    )
}
