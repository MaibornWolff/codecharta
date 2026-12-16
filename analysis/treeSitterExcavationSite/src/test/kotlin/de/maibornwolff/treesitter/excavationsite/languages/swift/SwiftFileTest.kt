package de.maibornwolff.treesitter.excavationsite.languages.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.SwiftImport
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftFileTest {
    private fun fileOf(code: String) = TreeSitterDependencies.swiftFile(code.trimIndent())

    private fun declarationOf(code: String, name: String): SwiftDeclaration = fileOf(code).declarations.single { it.name == name }

    private fun namesUsedBy(code: String, name: String): List<List<String>> = declarationOf(code, name)
        .uses
        .filterNot {
            it.isMember
        }.map { it.segments }

    @Test
    fun `should read plain, scoped and exported imports`() {
        // Arrange
        val code = """
            import Foundation
            @testable import Cellar
            import struct Cellar.Speed
            @_exported import Kit
        """

        // Act
        val imports = fileOf(code).imports

        // Assert
        assertThat(imports).containsExactly(
            SwiftImport("Foundation"),
            SwiftImport("Cellar"),
            SwiftImport("Cellar", "Speed"),
            SwiftImport("Kit", isExported = true)
        )
    }

    @Test
    fun `should read the kind and access of each top-level declaration`() {
        // Arrange
        val code = """
            class Creature {}
            private struct Helper {}
            actor Den {}
            enum Mood {}
            protocol Fightable {}
            typealias Herd = [Creature]
            fileprivate func rollD20() -> Int { 20 }
            let sides = 20, other = 3
            macro roll() = #externalMacro(module: "D", type: "R")
        """

        // Act
        val declarations = fileOf(code).declarations.map { Triple(it.name, it.kind, it.isFilePrivate) }

        // Assert
        assertThat(declarations).containsExactly(
            Triple("Creature", SwiftDeclarationKind.CLASS, false),
            Triple("Helper", SwiftDeclarationKind.STRUCT, true),
            Triple("Den", SwiftDeclarationKind.ACTOR, false),
            Triple("Mood", SwiftDeclarationKind.ENUM, false),
            Triple("Fightable", SwiftDeclarationKind.PROTOCOL, false),
            Triple("Herd", SwiftDeclarationKind.TYPE_ALIAS, false),
            Triple("rollD20", SwiftDeclarationKind.FUNCTION, true),
            Triple("sides", SwiftDeclarationKind.VARIABLE, false),
            Triple("other", SwiftDeclarationKind.VARIABLE, false),
            Triple("roll", SwiftDeclarationKind.MACRO, false)
        )
    }

    @Test
    fun `should read an extension with the type it extends as written`() {
        // Arrange
        val code = """
            extension Cellar.Creature: Wanderer {
                func describe() -> String { "" }
            }
        """

        // Act
        val extension = declarationOf(code, "Creature")

        // Assert
        assertThat(extension.kind).isEqualTo(SwiftDeclarationKind.EXTENSION)
        assertThat(extension.extendedType).containsExactly("Cellar", "Creature")
        assertThat(extension.uses).containsExactly(SwiftUse(listOf("Wanderer"), TypeUsage.INHERITANCE), SwiftUse(listOf("String")))
        assertThat(extension.members).containsExactly("describe")
    }

    @Test
    fun `should read nested types as declarations of their own`() {
        // Arrange
        val code = """
            enum DTO {
                struct Creature {
                    let speed: Speed
                }
                typealias Herd = [Centaur]
                static let version = Version()
            }
        """

        // Act
        val dto = declarationOf(code, "DTO")

        // Assert
        assertThat(dto.uses.map { it.segments }).containsExactly(listOf("Version"))
        assertThat(dto.members).containsExactly("version")
        assertThat(dto.nestedTypes.map { it.name to it.uses.map { use -> use.segments } }).containsExactly(
            "Creature" to listOf(listOf("Speed")),
            "Herd" to listOf(listOf("Centaur"))
        )
    }

    @Test
    fun `should read the members a type declares`() {
        // Arrange
        val code = """
            enum Creature {
                case centaur, dragon(Int)
                var speed: Int { 1 }
                func roll() {}
            }
            protocol Fightable {
                associatedtype Weapon
                var armor: Int { get }
                func attack()
            }
        """

        // Act
        val members = fileOf(code).declarations.map { it.members }

        // Assert
        assertThat(members).containsExactly(setOf("centaur", "dragon", "speed", "roll"), setOf("Weapon", "armor", "attack"))
    }

    @Test
    fun `should read the inheritance clause as inheritance and its type arguments as usage`() {
        // Arrange
        val code = "final class Centaur: Creature, Lair<Speed> where Speed: Fightable {}"

        // Act
        val uses = declarationOf(code, "Centaur").uses

        // Assert
        assertThat(uses).containsExactly(
            SwiftUse(listOf("Creature"), TypeUsage.INHERITANCE),
            SwiftUse(listOf("Lair"), TypeUsage.INHERITANCE),
            SwiftUse(listOf("Speed")),
            SwiftUse(listOf("Fightable"))
        )
    }

    @Test
    fun `should read types, calls and chains of names in signatures and bodies`() {
        // Arrange
        val code = """
            func run(_ all: [CreatureId: Creature], lair: DTO.Lair?) throws(DiceError) -> some Fightable {
                let hit = \Creature.hitPoints
                let kind = Centaur.self
                let points = HitPoints.full
                _ = rollD20() + sides
                _ = "\(Dice.roll())"
                return Cellar.Speed()
            }
        """

        // Act
        val names = namesUsedBy(code, "run")

        // Assert
        assertThat(names).containsExactly(
            listOf("CreatureId"),
            listOf("Creature"),
            listOf("DTO", "Lair"),
            listOf("DiceError"),
            listOf("Fightable"),
            listOf("Creature", "hitPoints"),
            listOf("Centaur", "self"),
            listOf("HitPoints", "full"),
            listOf("rollD20"),
            listOf("sides"),
            listOf("Dice", "roll"),
            listOf("Cellar", "Speed")
        )
    }

    @Test
    fun `should leave out members after a dot and members written without their type`() {
        // Arrange
        val code = """
            func fly(_ move: (SpeedType) -> Void, creature: Creature) {
                move(.flying)
                _ = creature.hitPoints()
                _ = make().speed
            }
        """

        // Act
        val names = namesUsedBy(code, "fly")

        // Assert
        assertThat(names).containsExactly(listOf("SpeedType"), listOf("Void"), listOf("Creature"), listOf("make"))
    }

    @Test
    fun `should read each name written after a dot as a member use, whatever its receiver`() {
        // Arrange
        val code = """
            func dress(_ title: String, roll: (Int) -> Void) {
                _ = title.shouted().whispered
                _ = Color.tavern.dimmed
                roll(.d20)
                _ = make()?.speed
            }
        """

        // Act
        val uses = declarationOf(code, "dress").uses
        val members = uses.filter { it.isMember }.map { it.segments.single() }

        // Assert
        assertThat(members).containsExactlyInAnyOrder("shouted", "whispered", "tavern", "dimmed", "d20", "speed")
        assertThat(uses.filterNot { it.isMember }.map { it.segments }).containsExactly(
            listOf("String"),
            listOf("Int"),
            listOf("Void"),
            listOf("Color", "tavern", "dimmed"),
            listOf("make")
        )
    }

    @Test
    fun `should read the members of a key path and keep self as the receiver of a member of self`() {
        // Arrange
        val code = """
            struct Banner {
                @Lantern(\.glow) var glow
                let points = \Creature.hitPoints
                func shine() -> String { self.glow.flicker }
            }
        """

        // Act
        val members = declarationOf(code, "Banner").uses.filter { it.isMember }.map { it.segments }

        // Assert
        assertThat(members).containsExactlyInAnyOrder(
            listOf("glow"),
            listOf("hitPoints"),
            listOf("self", "glow"),
            listOf("flicker")
        )
    }

    @Test
    fun `should leave out parameters, generic parameters, locals and closure parameters`() {
        // Arrange
        val code = """
            func run<Speed>(speed: Speed, dice: Int) -> Int {
                let roll = 4
                func local() -> Int { roll }
                return [1].map { armor in armor + speed + dice + roll + local() }.count + bonus
            }
        """

        // Act
        val names = namesUsedBy(code, "run")

        // Assert
        assertThat(names).containsExactly(listOf("Int"), listOf("bonus"))
    }

    @Test
    fun `should bind if let in its branch and guard let in the rest of its block`() {
        // Arrange
        val code = """
            func run(value: Int?) -> Int {
                if let bonus = value { _ = bonus } else { _ = bonus }
                guard let speed = value else { return armor }
                return speed
            }
        """

        // Act
        val names = namesUsedBy(code, "run")

        // Assert
        assertThat(names).containsExactly(listOf("Int"), listOf("bonus"), listOf("armor"))
    }

    @Test
    fun `should bind the variables of loops, cases and catches in their branch`() {
        // Arrange
        val code = """
            func count(_ loot: Loot, _ all: [Int]) {
                for creature in all { _ = creature }
                switch loot {
                case let .coins(amount): _ = amount
                case let centaur as Centaur: _ = centaur
                default: break
                }
                do { try check() } catch let failure as DiceError { _ = failure } catch { _ = error }
                _ = creature
            }
        """

        // Act
        val names = namesUsedBy(code, "count")

        // Assert
        assertThat(
            names
        ).containsExactly(listOf("Loot"), listOf("Int"), listOf("Centaur"), listOf("check"), listOf("DiceError"), listOf("creature"))
    }

    @Test
    fun `should read attributes and macros as uses`() {
        // Arrange
        val code = """
            @Tracked
            struct Creature {
                @NonNegative var hitPoints: Int
                @Rolled(sides: Dice.max) var initiative: Int
                let bonus = #roll(20)
            }
        """

        // Act
        val names = namesUsedBy(code, "Creature")

        // Assert
        assertThat(names).containsExactly(
            listOf("Tracked"),
            listOf("NonNegative"),
            listOf("Int"),
            listOf("Rolled"),
            listOf("Dice", "max"),
            listOf("roll")
        )
    }

    @Test
    fun `should read the branches of an if directive as declarations of the file`() {
        // Arrange
        val code = """
            #if os(iOS)
            struct Platform { let screen: Screen }
            #else
            struct Platform { let terminal: Terminal }
            #endif
        """

        // Act
        val platforms = fileOf(code).declarations.map { it.name to it.uses.map { use -> use.segments } }

        // Assert
        assertThat(platforms).containsExactly("Platform" to listOf(listOf("Screen")), "Platform" to listOf(listOf("Terminal")))
    }

    @Test
    fun `should read what top-level code uses`() {
        // Arrange
        val code = """
            import Cellar
            let app = Tavern()
            app.open(with: Dice.d20)
        """

        // Act
        val file = fileOf(code)

        // Assert
        assertThat(file.declarations.map { it.name }).containsExactly("app")
        assertThat(
            file.script?.filterNot { it.isMember }?.map { it.segments }
        ).containsExactly(listOf("app", "open"), listOf("Dice", "d20"))
        assertThat(file.script?.filter { it.isMember }?.map { it.segments.single() }).containsExactly("open", "d20")
    }

    @Test
    fun `should have no script for operator and precedence group declarations`() {
        // Arrange
        val code = """
            precedencegroup RollPrecedence { associativity: left }
            infix operator <=>: RollPrecedence
        """

        // Act
        val script = fileOf(code).script

        // Assert
        assertThat(script).isNull()
    }

    @Test
    fun `should have no script without top-level code`() {
        // Arrange
        val code = "struct Creature {}"

        // Act
        val script = fileOf(code).script

        // Assert
        assertThat(script).isNull()
    }
}
