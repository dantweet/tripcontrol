package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.material.icons.rounded.Flag
import android.content.Context
import androidx.compose.material.icons.Icons
import com.dantweet.loungeflightcontrol.R
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Airlines
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Attractions
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

object AppIcons {
    val Home = Icons.Rounded.Home
    val Lounge = Icons.Rounded.Weekend
    val CreditCard = Icons.Rounded.CreditCard
    val History = Icons.Rounded.History
    val Settings = Icons.Rounded.Settings

    val ArrowBack = Icons.AutoMirrored.Rounded.ArrowBack
    val ChevronRight = Icons.AutoMirrored.Rounded.KeyboardArrowRight
    val ChevronLeft = Icons.AutoMirrored.Rounded.KeyboardArrowLeft
    val ChevronUp = Icons.Rounded.KeyboardArrowUp
    val ChevronDown = Icons.Rounded.KeyboardArrowDown
    val Search = Icons.Rounded.Search
    val SearchOff = Icons.Rounded.SearchOff
    val Tune = Icons.Rounded.Tune
    val Close = Icons.Rounded.Close
    val Add = Icons.Rounded.Add
    val Remove = Icons.Rounded.Remove
    val Check = Icons.Rounded.Check
    val CheckCircle = Icons.Rounded.CheckCircle
    // AJUSTE (redesign Novo Voo/Editar Voo — banner de status de busca):
    // ícones dos estados Loading ("sync", girando) e ApiError/RateLimited
    // ("error"), ver LookupStatusRow em FlightFormScreen.kt. Sem uso anterior
    // no app — não afeta nenhum outro lugar.
    val Sync = Icons.Rounded.Sync
    val ErrorIcon = Icons.Rounded.Error
    val Star = Icons.Rounded.Star
    val StarBorder = Icons.Rounded.StarBorder
    val Bookmark = Icons.Rounded.Bookmark
    val BookmarkBorder = Icons.Rounded.BookmarkBorder
    val Flight = Icons.Rounded.Flight
    val Lock = Icons.Rounded.Lock
    val FlightTakeoff = Icons.Rounded.FlightTakeoff
    val FlightLand = Icons.Rounded.FlightLand
    val Seat = Icons.Rounded.EventSeat
    val Gate = Icons.Rounded.MeetingRoom
    val Luggage = Icons.Rounded.Luggage
    val Schedule = Icons.Rounded.Schedule
    val CalendarToday = Icons.Rounded.CalendarToday
    val ConfirmationNumber = Icons.Rounded.ConfirmationNumber
    val Group = Icons.Rounded.Group
    val Person = Icons.Rounded.Person
    val Payments = Icons.Rounded.Payments
    // AJUSTE (ícone do botão Despesas): usado só no botão "Despesas" da tela
    // da viagem — Payments (cifrão) segue usado em todo o resto do app
    // (ex.: AppTopBar de ExpensesScreen), sem alteração.
    val Receipt = Icons.Rounded.ReceiptLong
    // AJUSTE (ícone da tela "Resumo das Despesas"): cifrão avulso — associação
    // mais direta com dinheiro/valores financeiros do que Payments (que já é
    // usado em outros contextos de Despesas). Usado exclusivamente no card de
    // participante da tela de Resumo.
    val Money = Icons.Rounded.AttachMoney
    // AJUSTE (menu "Duplicar" da lista de Viagens): ícone genérico de cópia,
    // usado exclusivamente no menu contextual de duplicação de viagem.
    val Duplicate = Icons.Rounded.ContentCopy
    // AJUSTE (resumo financeiro de Despesas): indicadores de "a receber"
    // ("Devem a você") e "a pagar" ("Você deve") no resumo no topo da tela.
    val TrendingUp = Icons.Rounded.TrendingUp
    val TrendingDown = Icons.Rounded.TrendingDown
    val LocationOn = Icons.Rounded.LocationOn
    val Phone = Icons.Rounded.Phone
    val Notes = Icons.AutoMirrored.Rounded.Notes
    val Route = Icons.Rounded.Route
    val Info = Icons.Rounded.Info
    // AJUSTE (ícone de "Visualizar voo" no card de Voos): info_outline, para
    // não ser confundido com o olho de mostrar/ocultar valores (AppIcons.Visibility,
    // usado em Despesas) — ação/destino do botão não mudaram, só o glifo.
    val InfoOutline = Icons.Outlined.Info
    val AllInclusive = Icons.Rounded.AllInclusive
    val DarkMode = Icons.Rounded.DarkMode
    val LightMode = Icons.Rounded.LightMode
    val ThemeAuto = Icons.Rounded.BrightnessAuto
    val Palette = Icons.Rounded.Palette
    val Language = Icons.Rounded.Language
    val CloudUpload = Icons.Rounded.CloudUpload
    val Download = Icons.Rounded.Download
    // AJUSTE (Retrospectiva do ano): card da Home e botão "Compartilhar retrospectiva".
    val Retrospective = Icons.Rounded.AutoAwesome
    val Share = Icons.Rounded.Share
    val OtherApps = Icons.Rounded.Apps
    // AJUSTE (ícones de Backup Local/Backup em Nuvem): "Backup Local" é
    // armazenamento no próprio aparelho, nunca a nuvem — usado só nesse
    // contexto, para não confundir com AppIcons.CloudUpload.
    val Storage = Icons.Rounded.Storage
    // AJUSTE (ícone da ação Restaurar): seta circular de retorno, em vez do
    // download (seta para baixo) usado anteriormente — a ação continua sendo
    // restaurar um backup em nuvem, só a representação visual muda.
    val Restore = Icons.Rounded.Restore
    val Delete = Icons.Rounded.DeleteOutline
    val Edit = Icons.Rounded.Edit
    // AJUSTE (Rodada 13): "Reportar erro" no detalhe da sala.
    val Flag = Icons.Rounded.Flag
    val Explore = Icons.Rounded.Explore
    val Visibility = Icons.Rounded.Visibility
    val VisibilityOff = Icons.Rounded.VisibilityOff
    val DirectionsBus = Icons.Rounded.DirectionsBus
    val Train = Icons.Rounded.Train
    val DirectionsBoat = Icons.Rounded.DirectionsBoat
    val Hotel = Icons.Rounded.Hotel
    val DirectionsCar = Icons.Rounded.DirectionsCar
    // Deliberately distinct from DirectionsCar (Aluguel de Veículos) — used only
    // for "Meios Próprios" (Carro type + aggregate header indicator), so the two
    // concepts stay visually separate.
    val Car = Icons.Rounded.DriveEta
    val Motorcycle = Icons.Rounded.TwoWheeler
    val Bicycle = Icons.Rounded.PedalBike
    val Commute = Icons.Rounded.Commute
    // Material Icons Extended has no dedicated helicopter/horse glyphs — closest
    // available stand-ins, used consistently everywhere "Helicóptero"/"A cavalo" appear.
    val Helicopter = Icons.Rounded.Airlines
    val Walk = Icons.AutoMirrored.Rounded.DirectionsWalk
    val Horse = Icons.Rounded.Terrain

    fun amenity(tipo: String): ImageVector = when (tipo) {
        "wifi" -> Icons.Rounded.Wifi
        "food" -> Icons.Rounded.Restaurant
        "bar" -> Icons.Rounded.LocalBar
        "shower" -> Icons.Rounded.Shower
        "quiet" -> Icons.Rounded.Headphones
        "coffee" -> Icons.Rounded.LocalCafe
        "business" -> Icons.Rounded.BusinessCenter
        "kids" -> Icons.Rounded.ChildCare
        else -> Icons.Rounded.CheckCircle
    }

    fun amenityLabel(context: Context, tipo: String): String = when (tipo) {
        "wifi" -> context.getString(R.string.amenity_wifi)
        "food" -> context.getString(R.string.amenity_food)
        "bar" -> context.getString(R.string.amenity_bar)
        "shower" -> context.getString(R.string.amenity_shower)
        "quiet" -> context.getString(R.string.amenity_quiet)
        "coffee" -> context.getString(R.string.amenity_coffee)
        "business" -> context.getString(R.string.amenity_business)
        "kids" -> context.getString(R.string.amenity_kids)
        else -> tipo.replaceFirstChar { it.uppercase() }
    }

    // AJUSTE (ícones nos cards do Guia de Viagem): mesmo padrão de mapeamento
    // tipo->ícone de amenity() acima — recebe o nome bruto persistido
    // (TravelGuideEntryEntity.category, mesma convenção do enum
    // TravelGuideCategory) em vez do próprio enum, para este arquivo continuar
    // sem depender do pacote data.local.entity.
    fun travelGuideCategory(category: String?): ImageVector = when (category) {
        "RESTAURANT" -> Icons.Rounded.Restaurant
        "CAFE" -> Icons.Rounded.LocalCafe
        "BAR" -> Icons.Rounded.LocalBar
        "HOTEL" -> Icons.Rounded.Hotel
        "ATTRACTION" -> Icons.Rounded.Attractions
        "TOUR" -> Icons.Rounded.Explore
        "SHOP" -> Icons.Rounded.ShoppingBag
        "SERVICE" -> Icons.Rounded.Build
        "TRANSPORT" -> Icons.Rounded.DirectionsCar
        "CONTACT" -> Icons.Rounded.Person
        else -> Icons.Rounded.LocationOn
    }
}
