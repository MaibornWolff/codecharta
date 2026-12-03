package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.api.Language
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterExtraction
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DartExtractionTest {
    @Test
    fun `should extract the names of classes, mixins, extensions, enums and their constants`() {
        // Arrange
        val code = """
            class Creature {}
            mixin Fightable on Creature {}
            extension CreatureNames on Creature {}
            enum SpeedType { walking, flying }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("Creature", "Fightable", "CreatureNames", "SpeedType", "walking", "flying")
    }

    @Test
    fun `should extract the variables a pattern declares`() {
        // Arrange
        val code = """
            void measure() {
              var (width, height) = size();
              for (final (name, speed) in creatures) {}
            }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("measure", "width", "height", "name", "speed")
    }

    @Test
    fun `should extract the name of an extension type and its representation`() {
        // Arrange
        val code = """
            extension type CreatureId(int value) {}
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("CreatureId", "value")
    }

    @Test
    fun `should extract the names of type aliases and type parameters`() {
        // Arrange
        val code = """
            typedef DiceRoll = int Function(int sides);
            typedef int LegacyRoll(int sides);
            class Repository<Entity> {}
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("DiceRoll", "LegacyRoll", "sides", "Repository", "Entity")
    }

    @Test
    fun `should extract functions, accessors and their parameters`() {
        // Arrange
        val code = """
            int rollD20(int bonus, [int advantage = 0]) => 20;
            String get lairName => 'cellar';
            set walkingSpeed(int speed) {}
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("rollD20", "bonus", "advantage", "lairName", "walkingSpeed", "speed")
    }

    @Test
    fun `should extract the name of a named constructor but not repeat the class name of an unnamed one`() {
        // Arrange
        val code = """
            class Centaur {
              Centaur(this.name);
              const Centaur.stable();
              factory Centaur.wild(int age) => Centaur('wild');
            }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("Centaur", "stable", "wild", "age")
    }

    @Test
    fun `should extract fields, top-level variables and local variables`() {
        // Arrange
        val code = """
            const MAX_HIT_POINTS = 100;
            var dungeonLevel = 1;
            class HitPoints {
              final int current;
              static const int healing = 2;
              void rest() {
                final recovered = current + healing;
              }
            }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly(
            "MAX_HIT_POINTS",
            "dungeonLevel",
            "HitPoints",
            "current",
            "healing",
            "rest",
            "recovered"
        )
    }

    @Test
    fun `should extract loop variables, catch parameters and pattern variables`() {
        // Arrange
        val code = """
            void roam(List<Creature> creatures) {
              for (final creature in creatures) {}
              try {} catch (error, trace) {}
              if (creatures case [var leader, ...]) {}
            }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.identifiers).containsExactly("roam", "creatures", "creature", "error", "trace", "leader")
    }

    @Test
    fun `should extract line, block and documentation comments without their markers`() {
        // Arrange
        val code = """
            /// A creature that roams the cellar.
            /** Hit points drop when the creature takes damage. */
            // Rolls initiative for every creature.
            /* Counts the treasure hoard. */
            class Creature {}
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.comments).containsExactly(
            "A creature that roams the cellar.",
            "Hit points drop when the creature takes damage.",
            "Rolls initiative for every creature.",
            "Counts the treasure hoard."
        )
    }

    @Test
    fun `should leave out analyzer directives but keep a comment that only mentions one`() {
        // Arrange
        val code = """
            // ignore_for_file: public_member_api_docs
            class Creature {
              // ignore: constant_identifier_names
              static const MAX_HIT_POINTS = 300;
              // Creatures ignore the lair: they roam.
              void roam() {}
            }
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.comments).containsExactly("Creatures ignore the lair: they roam.")
    }

    @Test
    fun `should extract string content without quotes, raw prefixes or interpolations`() {
        // Arrange
        val code = """
            final greeting = 'No such creature in the dungeon: ${'$'}id';
            final lair = "Lair of ${'$'}{dragon.name} the old";
            final pattern = r'centaur-stable';
            final multi = '''
            Wandering centaur''';
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.strings).containsExactly(
            "No such creature in the dungeon:  ",
            "Lair of   the old",
            "centaur-stable",
            "\nWandering centaur"
        )
    }

    @Test
    fun `should join adjacent strings into one`() {
        // Arrange
        val code = """
            final description = 'Centaurs and ' "dragons";
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.strings).containsExactly("Centaurs and dragons")
    }

    @Test
    fun `should leave a comment between adjacent strings out of the string`() {
        // Arrange
        val code = """
            final lair = 'The dragon guards ' // don't translate
                /* lair */ "the hoard";
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.strings).containsExactly("The dragon guards the hoard")
    }

    @Test
    fun `should not extract the paths of imports, exports and parts as strings`() {
        // Arrange
        val code = """
            import 'package:cellar/creature.dart';
            export 'src/dice.dart';
            part 'hit_points.dart';
            final label = 'cellar';
        """.trimIndent()

        // Act
        val result = TreeSitterExtraction.extract(code, Language.DART)

        // Assert
        assertThat(result.strings).containsExactly("cellar")
    }
}
