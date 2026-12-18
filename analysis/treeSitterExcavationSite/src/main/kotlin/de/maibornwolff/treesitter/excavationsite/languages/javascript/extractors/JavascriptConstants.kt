package de.maibornwolff.treesitter.excavationsite.languages.javascript.extractors

internal const val DEFAULT_EXPORT = "DEFAULT_EXPORT"
internal const val DEFAULT_KEYWORD = "default"

// The first segment of the parent path of a declaration in `declare module 'name'`, whose path is the module name and
// not below the file; any other parent path is below the file, as the namespace a declaration is a member of
internal const val AMBIENT_MODULE = "AMBIENT_MODULE"
internal const val MODULE_SCRIPT = "MODULE_SCRIPT"
internal const val GLOBAL_SCOPE = "GLOBAL"
internal val JSX_TAG_ELEMENTS = setOf("jsx_opening_element", "jsx_self_closing_element", "jsx_closing_element")

// A module specifier is reported as its segments, `'../ui/Card'` as `..`, `ui`, `Card`
internal const val SPECIFIER_SEPARATOR = "/"

internal fun normalizeDefaultKeyword(name: String): String = if (name == DEFAULT_KEYWORD) DEFAULT_EXPORT else name

// Shared tree-sitter node-type constants used across JS/TS/TSX extractors
internal const val TYPE_IDENTIFIER = "type_identifier"
internal const val IDENTIFIER = "identifier"
internal const val STRING = "string"
internal const val STRING_FRAGMENT = "string_fragment"
internal const val CALL_EXPRESSION = "call_expression"
internal const val PROPERTY_IDENTIFIER = "property_identifier"
internal const val IMPORT_CLAUSE = "import_clause"
internal const val IMPORT_REQUIRE_CLAUSE = "import_require_clause"
internal const val NAMESPACE_IMPORT = "namespace_import"
internal const val NAMESPACE_EXPORT = "namespace_export"
internal const val NAMED_IMPORTS = "named_imports"
internal const val IMPORT_SPECIFIER = "import_specifier"
internal const val EXPORT_CLAUSE = "export_clause"
internal const val EXPORT_SPECIFIER = "export_specifier"
internal const val VARIABLE_DECLARATOR = "variable_declarator"
internal const val OBJECT_PATTERN = "object_pattern"
internal const val ARRAY_PATTERN = "array_pattern"
internal const val SHORTHAND_PROPERTY_IDENTIFIER_PATTERN = "shorthand_property_identifier_pattern"
internal const val PAIR_PATTERN = "pair_pattern"
internal const val REQUIRE = "require"
internal const val IMPORT_STATEMENT = "import_statement"
internal const val EXPORT_STATEMENT = "export_statement"
internal const val DECORATOR = "decorator"
internal const val ARGUMENTS = "arguments"
internal const val OBJECT = "object"
internal const val PAIR = "pair"
internal const val VALUE_FIELD = "value"
internal const val TEMPLATE_STRING = "template_string"
internal const val TEMPLATE_SUBSTITUTION = "template_substitution"
internal const val ARRAY = "array"
internal const val CLASS_DECLARATION = "class_declaration"
internal const val ABSTRACT_CLASS_DECLARATION = "abstract_class_declaration"
internal const val TYPE_ALIAS_DECLARATION = "type_alias_declaration"
