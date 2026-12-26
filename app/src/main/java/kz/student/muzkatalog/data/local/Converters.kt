package kz.student.muzkatalog.data.local

import androidx.room.TypeConverter
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.SearchType

/**
 * SQLite enum-ды білмейді, сондықтан оны мәтін ретінде сақтаймыз.
 */
class Converters {
    @TypeConverter
    fun fromSearchType(type: SearchType): String = type.name

    @TypeConverter
    fun toSearchType(value: String): SearchType = SearchType.valueOf(value)

    @TypeConverter
    fun fromCatalogSection(section: CatalogSection): String = section.name

    @TypeConverter
    fun toCatalogSection(value: String): CatalogSection = CatalogSection.valueOf(value)
}
