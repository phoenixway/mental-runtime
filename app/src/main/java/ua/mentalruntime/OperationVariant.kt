package ua.mentalruntime

data class OperationVariant(
    val id: String = newId(),
    val name: String,
    val description: String = "",
    val template: String
)

data class Operation(
    val id: String = newId(),
    val name: String,
    val variants: List<OperationVariant>,
    val defaultVariantId: String
) {
    init {
        require(variants.map { it.id }.toSet().size == variants.size)
        require(variants.any { it.id == defaultVariantId })
    }

    constructor(id: String = newId(), name: String, template: String) : this(
        id, name, listOf(OperationVariant("$id:standard", "Стандартний", template = template)), "$id:standard"
    )

    val defaultVariant get() = variant(defaultVariantId)
    val template get() = defaultVariant.template

    fun variant(id: String): OperationVariant = variants.first { it.id == id }
}
