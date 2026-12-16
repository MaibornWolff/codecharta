package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model

/**
 * @property alternativeName a second name the same use may mean, as `NameAttribute` for a C# attribute written `[Name]`
 * @property fallbacks what the use means, in order, when its own name names nothing, as a Python name a wildcard import
 *   may or may not bind
 * @property kinds the kinds of declaration the use can mean (`Node.kind`); empty for any
 * @property files the files whose declaration of the path the use means, as the Swift extensions that add a member it
 *   calls; empty for those the copy rules pick
 */
data class Type(
    val name: String,
    val usageSource: TypeOfUsage,
    val genericTypes: List<Type>,
    val resolvedPath: Path? = null,
    val alternativeName: String? = null,
    val fallbacks: List<Type> = emptyList(),
    val kinds: Set<String> = emptySet(),
    val files: Set<FilePath> = emptySet()
) {
    companion object {
        fun generic(name: String, genericTypes: List<Type>) = Type(name.trim(), TypeOfUsage.USAGE, genericTypes)

        fun generic(name: String, genericTypes: List<Type>, typeOfUsage: TypeOfUsage) = Type(name.trim(), typeOfUsage, genericTypes)

        fun simple(name: String) = Type(name.trim(), TypeOfUsage.USAGE, listOf())

        fun simple(name: String, typeOfUsage: TypeOfUsage) = Type(name.trim(), typeOfUsage, listOf())

        fun unparsable() = Type("unparsable_type_in_analysis", TypeOfUsage.USAGE, listOf())
    }

    fun isUppercase() = name.firstOrNull()?.isUpperCase() ?: false

    fun containedTypes(): List<Type> = genericTypes.flatMap { it.containedTypes() } + this

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Type

        if (name != other.name) return false
        if (genericTypes != other.genericTypes) return false
        if (resolvedPath != other.resolvedPath) return false
        if (alternativeName != other.alternativeName) return false
        if (fallbacks != other.fallbacks) return false
        if (kinds != other.kinds) return false
        if (files != other.files) return false

        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + genericTypes.hashCode()
        result = 31 * result + (resolvedPath?.hashCode() ?: 0)
        result = 31 * result + (alternativeName?.hashCode() ?: 0)
        result = 31 * result + fallbacks.hashCode()
        result = 31 * result + kinds.hashCode()
        result = 31 * result + files.hashCode()
        return result
    }

    override fun toString(): String {
        if (genericTypes.isEmpty()) return name
        return "$name$genericTypes"
    }
}
