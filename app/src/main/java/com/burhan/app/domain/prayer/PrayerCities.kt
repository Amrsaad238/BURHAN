package com.burhan.app.domain.prayer

data class City(val id: String, val name: String, val latitude: Double, val longitude: Double)

/** Egyptian cities (approximate city-centre coordinates, accurate to well under a minute of prayer time). */
object PrayerCities {
    const val DEFAULT_ID = "october6"

    val all: List<City> = listOf(
        City("cairo", "القاهرة", 30.0444, 31.2357),
        City("giza", "الجيزة", 30.0131, 31.2089),
        City("october6", "6 أكتوبر", 29.9285, 30.9188),
        City("alexandria", "الإسكندرية", 31.2001, 29.9187),
        City("portsaid", "بورسعيد", 31.2653, 32.3019),
        City("suez", "السويس", 29.9668, 32.5498),
        City("ismailia", "الإسماعيلية", 30.5965, 32.2715),
        City("damietta", "دمياط", 31.4165, 31.8133),
        City("mansoura", "المنصورة", 31.0409, 31.3785),
        City("zagazig", "الزقازيق", 30.5877, 31.5020),
        City("tanta", "طنطا", 30.7865, 31.0004),
        City("faiyum", "الفيوم", 29.3084, 30.8428),
        City("beni_suef", "بني سويف", 29.0661, 31.0994),
        City("minya", "المنيا", 28.1099, 30.7503),
        City("asyut", "أسيوط", 27.1783, 31.1859),
        City("sohag", "سوهاج", 26.5591, 31.6948),
        City("qena", "قنا", 26.1551, 32.7160),
        City("luxor", "الأقصر", 25.6872, 32.6396),
        City("aswan", "أسوان", 24.0889, 32.8998),
        City("hurghada", "الغردقة", 27.2579, 33.8116),
        City("sharm", "شرم الشيخ", 27.9158, 34.3300),
        City("matrouh", "مرسى مطروح", 31.3543, 27.2373),
    )

    val default: City get() = all.first { it.id == DEFAULT_ID }

    fun byId(id: String?): City = all.firstOrNull { it.id == id } ?: default

    fun toLocation(city: City): PrayerLocation = PrayerLocation(city.name, city.latitude, city.longitude, isDevice = false)
}

object PrayerLocationResolver {
    /** Device location when auto-location is on and a fix exists; otherwise the chosen city (default: 6 أكتوبر). */
    fun resolve(cityId: String?, autoLocation: Boolean, autoLat: Double?, autoLon: Double?): PrayerLocation {
        if (autoLocation && autoLat != null && autoLon != null) {
            return PrayerLocation(name = "", latitude = autoLat, longitude = autoLon, isDevice = true)
        }
        return PrayerCities.toLocation(PrayerCities.byId(cityId))
    }
}
