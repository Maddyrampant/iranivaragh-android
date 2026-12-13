package ir.iraniyaragh.core.model

data class TechnicalComparisonRow(
    val categoryId: String,
    val attributeCode: String,
    val label: String,
    val cells: List<TechnicalComparisonCell>,
)

sealed interface TechnicalComparisonCell {
    data object NotComparable : TechnicalComparisonCell
    data object Missing : TechnicalComparisonCell
    data class Values(val labels: List<String>, val codes: List<String>) : TechnicalComparisonCell
}

fun technicalComparisonRows(products: List<ProductDetail>, differencesOnly: Boolean): List<TechnicalComparisonRow> {
    fun attributes(detail: ProductDetail) =
        detail.variants.filter { it.isActive }.flatMap { it.attributeValues }
            .filter { it.attributeCode.isNotBlank() && it.optionCode.isNotBlank() && it.optionLabel.isNotBlank() }
            .groupBy { it.attributeCode }

    val detailAttributes = products.map(::attributes)
    val keys = linkedMapOf<Pair<String, String>, String>()
    products.forEachIndexed { index, detail ->
        val category = detail.product.categoryId?.takeIf { it.isNotBlank() } ?: return@forEachIndexed
        detailAttributes[index].forEach { (code, values) ->
            keys.putIfAbsent(category to code, values.first().attributeName.ifBlank { code })
        }
    }
    return keys.mapNotNull { (key, label) ->
        val (category, code) = key
        val cells = products.mapIndexed { index, detail ->
            if (detail.product.categoryId != category) TechnicalComparisonCell.NotComparable
            else {
                val values = detailAttributes[index][code].orEmpty().distinctBy { it.optionCode }.sortedBy { it.optionCode }
                if (values.isEmpty()) TechnicalComparisonCell.Missing
                else TechnicalComparisonCell.Values(values.map { it.optionLabel }, values.map { it.optionCode })
            }
        }
        val identical = cells.filterIsInstance<TechnicalComparisonCell.Values>().size == cells.size &&
            cells.filterIsInstance<TechnicalComparisonCell.Values>().map { it.codes }.distinct().size == 1
        if (differencesOnly && identical) null else TechnicalComparisonRow(category, code, label, cells)
    }
}
