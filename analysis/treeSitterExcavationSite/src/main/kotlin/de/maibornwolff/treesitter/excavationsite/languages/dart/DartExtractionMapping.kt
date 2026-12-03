package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.DartComments
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.DartNodeTypes
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.DartStrings
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.extractConstructorName
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.extractLoopVariables
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.extractPatternVariables
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.extractRepresentationField
import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.extractTypeAliasName
import de.maibornwolff.treesitter.excavationsite.shared.domain.CommentFormats
import de.maibornwolff.treesitter.excavationsite.shared.domain.Extract
import de.maibornwolff.treesitter.excavationsite.shared.domain.ExtractionMapping
import de.maibornwolff.treesitter.excavationsite.shared.domain.ExtractionStrategy

object DartExtractionMapping : ExtractionMapping {
    private const val IDENTIFIER = "identifier"
    private const val TYPE_IDENTIFIER = "type_identifier"

    override val nodeExtractions: Map<String, Extract> = buildMap {
        listOf(
            "class_definition",
            "extension_type_declaration",
            "mixin_declaration",
            "extension_declaration",
            "enum_declaration",
            "enum_constant",
            "function_signature",
            "getter_signature",
            "setter_signature",
            "formal_parameter",
            "initialized_identifier",
            "static_final_declaration",
            "initialized_variable_definition",
            "variable_pattern"
        ).forEach { put(it, Extract.Identifier(single = ExtractionStrategy.FirstChildByType(IDENTIFIER))) }
        put("type_parameter", Extract.Identifier(single = ExtractionStrategy.FirstChildByType(TYPE_IDENTIFIER)))
        put("type_alias", Extract.Identifier(customSingle = ::extractTypeAliasName))
        DartNodeTypes.CONSTRUCTOR_SIGNATURES.forEach { put(it, Extract.Identifier(customSingle = ::extractConstructorName)) }
        put("for_loop_parts", Extract.Identifier(customMulti = ::extractLoopVariables))
        put("pattern_variable_declaration", Extract.Identifier(customMulti = ::extractPatternVariables))
        put("representation_declaration", Extract.Identifier(customSingle = ::extractRepresentationField))
        put("catch_parameters", Extract.Identifier(multi = ExtractionStrategy.AllChildrenByType(IDENTIFIER)))

        DartNodeTypes.COMMENTS.forEach { put(it, Extract.Comment(CommentFormats.AutoDetect, custom = DartComments::proseOf)) }

        put("string_literal", Extract.StringLiteral(custom = DartStrings::contentOutsideDirectives, isRaw = DartStrings::isRaw))
    }
}
