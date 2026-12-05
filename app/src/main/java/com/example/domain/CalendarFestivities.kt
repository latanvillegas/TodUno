package com.example.domain

internal enum class FestivityKind(val label: String) {
    HOLIDAY("Feriado nacional"), CATALOG_HOLIDAY("Feriado nacional · catálogo"),
    PROJECTED_HOLIDAY("Feriado previsto · verificar normativa"),
    CULTURAL("Celebración cultural"), INTERNATIONAL("Conmemoración internacional"),
    RELIGIOUS("Celebración religiosa");

    val isHoliday: Boolean get() = this == HOLIDAY || this == CATALOG_HOLIDAY || this == PROJECTED_HOLIDAY
}
internal data class CalendarFestivity(val title: String, val icon: String, val kind: FestivityKind)
internal data class FestivityOptions(
    val countryCode: String = "PE", val holidays: Boolean = true, val cultural: Boolean = true,
    val international: Boolean = true, val religious: Boolean = true, val personal: Boolean = true,
    val countryCatalog: CountryHolidayCatalog? = null
) {
    val peru: Boolean get() = countryCode == "PE"
}

internal data class CountryHolidayCatalog(
    val countryCode: String,
    val coveredYears: Set<Int>,
    val entries: Map<String, List<CalendarFestivity>>
)

internal object CalendarFestivities {
    // D. Leg. 713 as amended; national recurring dates checked against gob.pe/feriados
    // for 2026. No claim about extraordinary, regional, historical or future decrees.
    const val VERIFIED_YEAR = 2026
    private data class Fixed(val month: Int, val day: Int, val title: String, val icon: String)
    private val national = listOf(
        Fixed(1,1,"Año Nuevo","🎆"), Fixed(5,1,"Día del Trabajo","👷"),
        Fixed(6,7,"Batalla de Arica y Día de la Bandera","🇵🇪"),
        Fixed(6,29,"San Pedro y San Pablo","⛪"), Fixed(7,23,"Día de la Fuerza Aérea del Perú","✈️"),
        Fixed(7,28,"Fiestas Patrias","🇵🇪"), Fixed(7,29,"Fiestas Patrias","🇵🇪"),
        Fixed(8,6,"Batalla de Junín","🇵🇪"), Fixed(8,30,"Santa Rosa de Lima","🌹"),
        Fixed(10,8,"Combate de Angamos","⚓"), Fixed(11,1,"Todos los Santos","🕯️"),
        Fixed(12,8,"Inmaculada Concepción","⛪"), Fixed(12,9,"Batalla de Ayacucho","🇵🇪"),
        Fixed(12,25,"Navidad","🎄")
    )
    private val cultural = listOf(Fixed(2,14,"San Valentín","❤️"), Fixed(10,31,"Halloween","🎃"))
    private val peruCultural = listOf(Fixed(6,24,"Día del Campesino","🌾"), Fixed(10,31,"Día de la Canción Criolla","🎸"))
    private val international = listOf(Fixed(3,8,"Día Internacional de la Mujer","🌷"),
        Fixed(4,22,"Día de la Tierra","🌎"), Fixed(6,5,"Día Mundial del Medio Ambiente","🌱"),
        Fixed(12,10,"Día de los Derechos Humanos","🕊️"))
    private val religious = listOf(Fixed(1,6,"Epifanía","⭐"), Fixed(11,2,"Día de los Fieles Difuntos","🕯️"),
        Fixed(12,24,"Nochebuena","🎄"))
    // Gregorian ecclesiastical computus (Meeus/Jones/Butcher).
    internal fun easter(year: Int): SimpleDate {
        require(year in 1583..4099)
        val a = year % 19; val b = year / 100; val c = year % 100
        val d = b / 4; val e = b % 4; val f = (b + 8) / 25
        val g = (b - f + 1) / 3; val h = (19*a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4; val l = (32 + 2*e + 2*i - h - k) % 7
        val m = (a + 11*h + 22*l) / 451
        val n = h + l - 7*m + 114
        return SimpleDate(year, n / 31, n % 31 + 1)
    }
    fun on(date: SimpleDate, options: FestivityOptions = FestivityOptions()): List<CalendarFestivity> {
        // Current-law catalog deliberately does not backdate holidays before its verified baseline.
        if (date.year !in VERIFIED_YEAR..AgendaPolicy.MAX_YEAR) return emptyList()
        return buildList {
            fun addFixed(entries: List<Fixed>, kind: FestivityKind) {
                entries.filter { it.month == date.month && it.day == date.day }.forEach {
                    add(CalendarFestivity(it.title, it.icon, kind))
                }
            }
            val holidayKind = if (date.year == VERIFIED_YEAR) FestivityKind.HOLIDAY else FestivityKind.PROJECTED_HOLIDAY
            val pascha = easter(date.year)
            if (options.peru && options.holidays) {
                addFixed(national, holidayKind)
                if (date == LunarAstronomer.addDays(pascha, -3)) add(CalendarFestivity("Jueves Santo","⛪",holidayKind))
                if (date == LunarAstronomer.addDays(pascha, -2)) add(CalendarFestivity("Viernes Santo","✝️",holidayKind))
            }
            if (!options.peru && options.countryCode.isNotEmpty()) {
                val catalog = options.countryCatalog?.takeIf {
                    it.countryCode == options.countryCode && date.year in it.coveredYears
                }
                catalog?.entries?.get(date.storageKey).orEmpty().forEach { event ->
                    if ((event.kind.isHoliday && options.holidays) ||
                        (event.kind == FestivityKind.CULTURAL && options.cultural)) add(event)
                }
            }
            if (options.cultural) {
                addFixed(cultural, FestivityKind.CULTURAL)
                if (options.peru) {
                    addFixed(peruCultural, FestivityKind.CULTURAL)
                    if (date.month == 5 && date.day in 8..14 && LunarAstronomer.getDayOfWeekSpanish(date.year, date.month, date.day).equals("domingo", true))
                        add(CalendarFestivity("Día de la Madre","💐",FestivityKind.CULTURAL))
                    if (date.month == 6 && date.day in 15..21 && LunarAstronomer.getDayOfWeekSpanish(date.year, date.month, date.day).equals("domingo", true))
                        add(CalendarFestivity("Día del Padre","👔",FestivityKind.CULTURAL))
                }
            }
            if (options.international) addFixed(international, FestivityKind.INTERNATIONAL)
            if (options.religious) {
                addFixed(religious, FestivityKind.RELIGIOUS)
                if (date == pascha) add(CalendarFestivity("Domingo de Resurrección","⛪",FestivityKind.RELIGIOUS))
            }
        }.distinctBy { it.title.trim().lowercase(java.util.Locale.ROOT) }
    }
}
