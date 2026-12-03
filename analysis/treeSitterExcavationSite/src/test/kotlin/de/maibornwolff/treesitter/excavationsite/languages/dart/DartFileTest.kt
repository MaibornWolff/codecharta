package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.api.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.api.DartDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.DartDirective
import de.maibornwolff.treesitter.excavationsite.api.DartDirectiveKind
import de.maibornwolff.treesitter.excavationsite.api.DartUse
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DartFileTest {
    private fun fileOf(code: String) = TreeSitterDependencies.dartFile(code.trimIndent())

    private fun usesOf(code: String, declaration: String): List<DartUse> = fileOf(code).declarations.single { it.name == declaration }.uses

    @Test
    fun `should read imports with their prefix and combinators`() {
        // Arrange
        val code = """
            import 'dart:async';
            import 'package:cellar/creature.dart' as model show Creature, Speed;
            import '../dice.dart' deferred as dice hide Unused;
        """

        // Act
        val directives = fileOf(code).directives

        // Assert
        assertThat(directives).containsExactly(
            DartDirective(DartDirectiveKind.IMPORT, listOf("dart:async")),
            DartDirective(DartDirectiveKind.IMPORT, listOf("package:cellar/creature.dart"), "model", setOf("Creature", "Speed")),
            DartDirective(DartDirectiveKind.IMPORT, listOf("../dice.dart"), "dice", hidden = setOf("Unused"))
        )
    }

    @Test
    fun `should read every uri of a conditional import`() {
        // Arrange
        val code = """
            import 'storage.dart' if (dart.library.io) 'storage_io.dart' if (dart.library.html) 'storage_web.dart';
        """

        // Act
        val directives = fileOf(code).directives

        // Assert
        assertThat(directives.single().uris).containsExactly("storage.dart", "storage_io.dart", "storage_web.dart")
    }

    @Test
    fun `should read exports, parts and the library a part belongs to`() {
        // Arrange
        val code = """
            library cellar.model;
            export 'src/creature.dart' show Creature;
            part 'creature.g.dart';
            part of 'model.dart';
            part of cellar.model;
        """

        // Act
        val directives = fileOf(code).directives

        // Assert
        assertThat(directives).containsExactly(
            DartDirective(DartDirectiveKind.LIBRARY, libraryName = "cellar.model"),
            DartDirective(DartDirectiveKind.EXPORT, listOf("src/creature.dart"), shown = setOf("Creature")),
            DartDirective(DartDirectiveKind.PART, listOf("creature.g.dart")),
            DartDirective(DartDirectiveKind.PART_OF, listOf("model.dart")),
            DartDirective(DartDirectiveKind.PART_OF, libraryName = "cellar.model")
        )
    }

    @Test
    fun `should read every kind of top-level declaration`() {
        // Arrange
        val code = """
            class Creature {}
            abstract interface class Attacker {}
            interface class Defender {}
            mixin Fightable {}
            enum SpeedType { walking }
            extension CreatureNames on Creature {}
            extension on String {}
            typedef Roll = int Function();
            int rollD20() => 20;
            String get lair => 'cellar';
            const maxHitPoints = 100, minHitPoints = 1;
            final Creature dragon = Creature();
        """

        // Act
        val declarations = fileOf(code).declarations

        // Assert
        assertThat(declarations.map { it.name to it.kind }).containsExactly(
            "Creature" to DartDeclarationKind.CLASS,
            "Attacker" to DartDeclarationKind.INTERFACE,
            "Defender" to DartDeclarationKind.CLASS,
            "Fightable" to DartDeclarationKind.MIXIN,
            "SpeedType" to DartDeclarationKind.ENUM,
            "CreatureNames" to DartDeclarationKind.EXTENSION,
            "extension on String" to DartDeclarationKind.EXTENSION,
            "Roll" to DartDeclarationKind.TYPE_ALIAS,
            "rollD20" to DartDeclarationKind.FUNCTION,
            "lair" to DartDeclarationKind.FUNCTION,
            "maxHitPoints" to DartDeclarationKind.VARIABLE,
            "minHitPoints" to DartDeclarationKind.VARIABLE,
            "dragon" to DartDeclarationKind.VARIABLE
        )
    }

    @Test
    fun `should tell inheritance, mixins and implementation apart from other uses`() {
        // Arrange
        val code = """
            class Centaur extends Creature<HitPoints> with Galloping implements Fightable {}
            mixin Galloping on Creature {}
        """

        // Act
        val centaur = usesOf(code, "Centaur")
        val galloping = usesOf(code, "Galloping")

        // Assert
        assertThat(centaur).containsExactlyInAnyOrder(
            DartUse("Creature", usage = TypeUsage.INHERITANCE),
            DartUse("HitPoints"),
            DartUse("Galloping", usage = TypeUsage.INHERITANCE),
            DartUse("Fightable", usage = TypeUsage.IMPLEMENTATION)
        )
        assertThat(galloping).containsExactly(DartUse("Creature", usage = TypeUsage.INHERITANCE))
    }

    @Test
    fun `should read a name behind an import prefix or a type as qualified`() {
        // Arrange
        val code = """
            @model.Entity()
            class Repository extends model.Base<model.Item> {
              model.Creature load() => model.Creature.create(CreatureType.beast);
            }
        """

        // Act
        val uses = usesOf(code, "Repository")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(
            DartUse("Entity", "model"),
            DartUse("Base", "model", TypeUsage.INHERITANCE),
            DartUse("Item", "model"),
            DartUse("Creature", "model"),
            DartUse("beast", "CreatureType")
        )
    }

    @Test
    fun `should leave out parameters, locals, members and type parameters`() {
        // Arrange
        val code = """
            class Stable<T> {
              final List<T> horses = [];
              int count = 0;
              void add(T horse, {required int age}) {
                final total = count + age;
                for (final other in horses) { print(other); }
                horses.add(horse);
                rollD20(total);
              }
            }
        """

        // Act
        val uses = usesOf(code, "Stable")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(DartUse("List"), DartUse("int"), DartUse("print"), DartUse("rollD20"))
    }

    @Test
    fun `should bind a local in its own member only and a member of the class in all of them`() {
        // Arrange
        val code = """
            class Game {
              int count = 0;
              void reroll() { final dice = count; }
              int play() => dice + count;
            }
        """

        // Act
        val uses = usesOf(code, "Game")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(DartUse("int"), DartUse("dice"))
    }

    @Test
    fun `should bind a local in its block, a catch or case variable in its branch and a parameter in its function`() {
        // Arrange
        val code = """
            void play(Object value) {
              if (value case int fate) { print(fate); } else { print(fate); }
              { final dice = 1; print(dice); }
              try { roll(); } on StateError catch (error) { print(error); } finally { print(error); }
              int twice(int hero) => hero * 2;
              print(dice + hero + twice(1));
            }
        """

        // Act
        val uses = usesOf(code, "play")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(
            DartUse("Object"),
            DartUse("int"),
            DartUse("print"),
            DartUse("fate"),
            DartUse("roll"),
            DartUse("StateError"),
            DartUse("error"),
            DartUse("dice"),
            DartUse("hero")
        )
    }

    @Test
    fun `should leave out member names after a dot, named arguments and cascades`() {
        // Arrange
        val code = """
            void heal(Creature creature) {
              creature.hitPoints.current = 1;
              final copy = Creature(name: creature.name)..rest();
            }
        """

        // Act
        val uses = usesOf(code, "heal")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(DartUse("Creature"))
    }

    @Test
    fun `should read the names in string interpolations, annotations and type tests`() {
        // Arrange
        val code = """
            @deprecated
            String describe(Object creature) => creature is Dragon ? 'A ${'$'}{lairOf(creature)}' : '${'$'}defaultName';
        """

        // Act
        val uses = usesOf(code, "describe")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(
            DartUse("deprecated"),
            DartUse("String"),
            DartUse("Object"),
            DartUse("Dragon"),
            DartUse("lairOf"),
            DartUse("defaultName")
        )
    }

    @Test
    fun `should give each variable of a statement the type and its own initializer`() {
        // Arrange
        val code = """
            final Creature dragon = Dragon(), centaur = Centaur();
        """

        // Act
        val declarations = fileOf(code).declarations

        // Assert
        assertThat(declarations).containsExactly(
            DartDeclaration("dragon", DartDeclarationKind.VARIABLE, listOf(DartUse("Creature"), DartUse("Dragon"))),
            DartDeclaration("centaur", DartDeclarationKind.VARIABLE, listOf(DartUse("Creature"), DartUse("Centaur")))
        )
    }

    @Test
    fun `should read the members an extension adds and whether it is unnamed`() {
        // Arrange
        val code = """
            extension CreatureNames on Creature {
              String get title => name;
              String describe() => title;
              set nickname(String value) {}
            }
            extension on String {
              bool get isBlank => trim().isEmpty;
            }
        """

        // Act
        val declarations = fileOf(code).declarations

        // Assert
        assertThat(declarations.map { Triple(it.name, it.members, it.isPrivate) }).containsExactly(
            Triple("CreatureNames", setOf("title", "describe", "nickname"), false),
            Triple("extension on String", setOf("isBlank"), true)
        )
    }

    @Test
    fun `should read the member names a declaration writes after a dot`() {
        // Arrange
        val code = """
            String describe(Creature creature) => creature.title.capitalize() + (creature?.lair ?? '')..trimLeft();
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration.selectedMembers).containsExactlyInAnyOrder("title", "capitalize", "lair", "trimLeft")
    }

    @Test
    fun `should read an extension type that binds its representation`() {
        // Arrange
        val code = """
            extension type CreatureId(int value) implements Comparable<CreatureId> {
              bool isAfter(CreatureId other) => value > other.value && isValid(other);
            }
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration.name to declaration.kind).isEqualTo("CreatureId" to DartDeclarationKind.EXTENSION_TYPE)
        assertThat(declaration.uses).containsExactlyInAnyOrder(
            DartUse("int"),
            DartUse("Comparable", usage = TypeUsage.IMPLEMENTATION),
            DartUse("bool"),
            DartUse("isValid")
        )
    }

    @Test
    fun `should read the unnamed library directive of Dart 3`() {
        // Arrange
        val code = """
            library;
            import 'model.dart';
        """

        // Act
        val directives = fileOf(code).directives

        // Assert
        assertThat(directives).containsExactly(
            DartDirective(DartDirectiveKind.LIBRARY),
            DartDirective(DartDirectiveKind.IMPORT, listOf("model.dart"))
        )
    }

    @Test
    fun `should bind the variables of a pattern declaration and read its field names as members`() {
        // Arrange
        val code = """
            void measure(Object shape) {
              var (width, height) = size();
              final Point(:x, y: top) = shape;
              final [first, ...rest] = corners;
              print(width + height + x + top + first + rest);
            }
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration.uses).containsExactlyInAnyOrder(
            DartUse("Object"),
            DartUse("size"),
            DartUse("Point"),
            DartUse("corners"),
            DartUse("print")
        )
        assertThat(declaration.selectedMembers).containsExactlyInAnyOrder("x", "y")
    }

    @Test
    fun `should bind the variables of a pattern in a for-in loop and use what it iterates`() {
        // Arrange
        val code = """
            void roam() {
              for (final (name, speed) in creatures) { print(name + speed); }
              for (final Point(:x) in corners) { print(x); }
            }
        """

        // Act
        val uses = usesOf(code, "roam")

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(DartUse("creatures"), DartUse("print"), DartUse("Point"), DartUse("corners"))
    }

    @Test
    fun `should read neither a statement label nor the field name of a matching pattern as a use`() {
        // Arrange
        val code = """
            void search(Object shape) {
              outer: for (final row in grid) { continue outer; }
              if (shape case Rect(width: final w)) { print(w); }
            }
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration.uses).containsExactlyInAnyOrder(DartUse("Object"), DartUse("grid"), DartUse("Rect"), DartUse("print"))
        assertThat(declaration.selectedMembers).containsExactlyInAnyOrder("width")
    }

    @Test
    fun `should read a mixin application class with its base, mixins and interfaces`() {
        // Arrange
        val code = """
            class Centaur = Creature with Galloping implements Fightable;
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration.name to declaration.kind).isEqualTo("Centaur" to DartDeclarationKind.CLASS)
        assertThat(declaration.uses).containsExactlyInAnyOrder(
            DartUse("Creature", usage = TypeUsage.INHERITANCE),
            DartUse("Galloping", usage = TypeUsage.INHERITANCE),
            DartUse("Fightable", usage = TypeUsage.IMPLEMENTATION)
        )
    }

    @Test
    fun `should read an external variable and name an unnamed extension after the whole type it extends`() {
        // Arrange
        val code = """
            external int maxHitPoints;
            extension on (int, int) { int get sum => 0; }
            extension on List<int> { int get total => 0; }
        """

        // Act
        val declarations = fileOf(code).declarations

        // Assert
        assertThat(declarations.map { it.name }).containsExactly(
            "maxHitPoints",
            "extension on (int, int)",
            "extension on List<int>"
        )
    }

    @Test
    fun `should name an old-style typedef by the name before its parameters`() {
        // Arrange
        val code = """
            typedef Creature Spawn(Lair lair);
        """

        // Act
        val declaration = fileOf(code).declarations.single()

        // Assert
        assertThat(declaration).isEqualTo(
            DartDeclaration("Spawn", DartDeclarationKind.TYPE_ALIAS, listOf(DartUse("Creature"), DartUse("Lair")))
        )
    }
}
