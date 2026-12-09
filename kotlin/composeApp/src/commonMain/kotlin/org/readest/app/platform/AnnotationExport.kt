package org.readest.app.platform

import org.readest.app.domain.Annotation
import org.readest.app.domain.Book

fun exportMoonPlusCsv(book: Book): String {
    val header = "book,title,text,note,location,createdAtMillis"
    val rows = book.annotations.map { annotation ->
        listOf(
            book.title,
            book.title,
            annotation.selectedText,
            annotation.note,
            annotation.location.orEmpty(),
            annotation.createdAtMillis.toString()
        ).joinToString(",") { value ->
            "\"${value.replace("\"", "\"\"")}\""
        }
    }
    return (listOf(header) + rows).joinToString("\n")
}

fun exportAnnotationsJson(book: Book): String =
    kotlinx.serialization.json.Json.encodeToString(
        AnnotationExport.serializer(),
        AnnotationExport(
            bookTitle = book.title,
            bookFormat = book.format.name,
            annotations = book.annotations
        )
    )

@kotlinx.serialization.Serializable
data class AnnotationExport(
    val bookTitle: String,
    val bookFormat: String,
    val annotations: List<Annotation>
)
