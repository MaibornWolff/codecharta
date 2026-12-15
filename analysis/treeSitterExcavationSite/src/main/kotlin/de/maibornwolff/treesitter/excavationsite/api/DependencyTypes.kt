@file:Suppress("unused")

package de.maibornwolff.treesitter.excavationsite.api

import de.maibornwolff.treesitter.excavationsite.languages.accesslayout.model.AccessLayout
import de.maibornwolff.treesitter.excavationsite.languages.accessmacro.model.AccessMacro
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDirective
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDirectiveKind
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartFile
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartUse
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiName
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiScript
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiSection
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiUnit
import de.maibornwolff.treesitter.excavationsite.languages.delphi.model.DelphiUnitKind
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustExternCrate
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustImpl
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustItem
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustItemKind
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustModDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustModule
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustNamespace
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustPath
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustUse
import de.maibornwolff.treesitter.excavationsite.languages.rust.model.RustVisibility
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.AccessQuery
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlMember
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlMemberKind
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlName
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlNameKind
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlObject
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlObjectKind
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlScript
import de.maibornwolff.treesitter.excavationsite.languages.sql.model.SqlStatements
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftFile
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftImport
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftUse
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaModule
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaModuleKind
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaName
import de.maibornwolff.treesitter.excavationsite.languages.vba.model.VbaNameKind
import de.maibornwolff.treesitter.excavationsite.shared.domain.AliasPathStart
import de.maibornwolff.treesitter.excavationsite.shared.domain.AngularDeclaration
import de.maibornwolff.treesitter.excavationsite.shared.domain.AngularSelector
import de.maibornwolff.treesitter.excavationsite.shared.domain.BundlerAlias
import de.maibornwolff.treesitter.excavationsite.shared.domain.ComponentRegistration
import de.maibornwolff.treesitter.excavationsite.shared.domain.Declaration
import de.maibornwolff.treesitter.excavationsite.shared.domain.DeclarationType
import de.maibornwolff.treesitter.excavationsite.shared.domain.DependencyResult
import de.maibornwolff.treesitter.excavationsite.shared.domain.EmbeddedDeclarations
import de.maibornwolff.treesitter.excavationsite.shared.domain.ImportDeclaration
import de.maibornwolff.treesitter.excavationsite.shared.domain.ImportKind
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage
import de.maibornwolff.treesitter.excavationsite.shared.domain.UsedType

// Re-export from shared.domain for public API consumers
typealias DependencyResult = DependencyResult
typealias Declaration = Declaration
typealias DeclarationType = DeclarationType
typealias ImportDeclaration = ImportDeclaration
typealias ImportKind = ImportKind
typealias TypeUsage = TypeUsage
typealias UsedType = UsedType
typealias BundlerAlias = BundlerAlias
typealias ComponentRegistration = ComponentRegistration
typealias AliasPathStart = AliasPathStart
typealias AngularDeclaration = AngularDeclaration
typealias AngularSelector = AngularSelector
typealias EmbeddedDeclarations = EmbeddedDeclarations
typealias DelphiUnit = DelphiUnit
typealias DelphiUnitKind = DelphiUnitKind
typealias DelphiSection = DelphiSection
typealias DelphiDeclaration = DelphiDeclaration
typealias DelphiDeclarationKind = DelphiDeclarationKind
typealias DelphiName = DelphiName
typealias DelphiScript = DelphiScript
typealias RustModule = RustModule
typealias RustModDeclaration = RustModDeclaration
typealias RustItem = RustItem
typealias RustItemKind = RustItemKind
typealias RustUse = RustUse
typealias RustImpl = RustImpl
typealias RustExternCrate = RustExternCrate
typealias RustPath = RustPath
typealias RustNamespace = RustNamespace
typealias RustVisibility = RustVisibility
typealias DartFile = DartFile
typealias DartDirective = DartDirective
typealias DartDirectiveKind = DartDirectiveKind
typealias DartDeclaration = DartDeclaration
typealias DartDeclarationKind = DartDeclarationKind
typealias DartUse = DartUse
typealias SwiftFile = SwiftFile
typealias SwiftImport = SwiftImport
typealias SwiftDeclaration = SwiftDeclaration
typealias SwiftDeclarationKind = SwiftDeclarationKind
typealias SwiftUse = SwiftUse
typealias SqlScript = SqlScript
typealias SqlObject = SqlObject
typealias SqlObjectKind = SqlObjectKind
typealias SqlMember = SqlMember
typealias SqlMemberKind = SqlMemberKind
typealias SqlStatements = SqlStatements
typealias AccessQuery = AccessQuery
typealias AccessLayout = AccessLayout
typealias AccessMacro = AccessMacro
typealias VbaModule = VbaModule
typealias VbaModuleKind = VbaModuleKind
typealias VbaDeclaration = VbaDeclaration
typealias VbaDeclarationKind = VbaDeclarationKind
typealias VbaName = VbaName
typealias VbaNameKind = VbaNameKind
typealias SqlName = SqlName
typealias SqlNameKind = SqlNameKind
