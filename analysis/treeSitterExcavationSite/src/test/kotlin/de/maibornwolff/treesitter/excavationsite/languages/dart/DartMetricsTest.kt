package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.api.Language
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterMetrics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DartMetricsTest {
    @Test
    fun `should count branches, loops and the conditional expression for logic complexity`() {
        // Arrange
        val code = """
            int resolve(int roll) {
              if (roll > 18) {
                return 2;
              } else if (roll > 10) {
                return 1;
              }
              for (var i = 0; i < roll; i++) {}
              for (final speed in speeds) {}
              while (roll > 0) { roll--; }
              do { roll++; } while (roll < 5);
              return roll > 1 ? 1 : 0;
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(7.0)
    }

    @Test
    fun `should count logical operators and null-aware operators for logic complexity`() {
        // Arrange
        val code = """
            void check(int? a, int? b) {
              final both = a != null && b != null || a == 0;
              final fallback = a ?? b ?? 0;
              a ??= 1;
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(5.0)
    }

    @Test
    fun `should count every case but not the default of a switch statement`() {
        // Arrange
        val code = """
            void describe(int value) {
              switch (value) {
                case 0:
                  print('zero');
                case 1:
                  print('one');
                default:
                  print('other');
              }
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(2.0)
    }

    @Test
    fun `should count the cases and guards of a switch expression but not its wildcard case`() {
        // Arrange
        val code = """
            String describe(Object creature) => switch (creature) {
              int hitPoints when hitPoints > 0 => 'alive',
              String name => name,
              _ => 'unknown',
            };
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(3.0)
    }

    @Test
    fun `should count every catch handler, with or without a catch clause`() {
        // Arrange
        val code = """
            void roll() {
              try {
                throwDice();
              } on FormatException {
                retry();
              } on StateError catch (error) {
                print(error);
              } catch (error) {
                print(error);
              } finally {
                cleanUp();
              }
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(3.0)
    }

    @Test
    fun `should count conditional and loop elements of a collection literal`() {
        // Arrange
        val code = """
            final badges = [if (isFlying) 'wings', for (final speed in speeds) speed.name];
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(2.0)
    }

    @Test
    fun `should count methods, accessors, constructors with a body and free functions as functions`() {
        // Arrange
        val code = """
            class Creature {
              Creature(this.name) {
                validate();
              }
              factory Creature.dragon() => Creature('dragon');
              String get label => name;
              set label(String value) { name = value; }
              void rest() {}
              static Creature of(String name) => Creature(name);
            }
            int rollD20() => 20;
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(7.0)
        assertThat(result.complexity).isEqualTo(7.0)
    }

    @Test
    fun `should not count abstract methods, external functions or constructors without a body as functions`() {
        // Arrange
        val code = """
            abstract class Fightable {
              const Fightable();
              Fightable.named(this.name) : super();
              void attack();
              external int get strength;
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(0.0)
    }

    @Test
    fun `should count the methods of an extension type as functions`() {
        // Arrange
        val code = """
            extension type CreatureId(int value) {
              bool get isValid => value > 0;
              CreatureId next() => CreatureId(value + 1);
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(2.0)
    }

    @Test
    fun `should not count a top-level external function as a function`() {
        // Arrange
        val code = """
            @Native<Int32 Function(Int32, Int32)>()
            external int nativeAdd(int left, int right);
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(0.0)
        assertThat(result.complexity).isEqualTo(0.0)
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(0.0)
    }

    @Test
    fun `should count a function-typed parameter once and not the parameters of its type`() {
        // Arrange
        val code = """
            void sortCreatures(int compare(int left, int right)) {}
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(1.0)
    }

    @Test
    fun `should count a lambda for complexity but not as a function`() {
        // Arrange
        val code = """
            final twice = (int value) => value * 2;
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(0.0)
        assertThat(result.complexity).isEqualTo(1.0)
    }

    @Test
    fun `should measure a method whose body stands beside its signature`() {
        // Arrange
        val code = """
            class EncounterResolver {
              int resolve(Creature attacker, Creature defender, int roll, [int bonus = 0]) {
                if (roll > 10 && bonus > 0) {
                  return roll + bonus;
                }
                return roll;
              }
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(4.0)
        assertThat(result.perFunctionMetrics["max_complexity_per_function"]).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["max_rloc_per_function"]).isEqualTo(4.0)
    }

    @Test
    fun `should measure a body that follows its signature without a space`() {
        // Arrange
        val code = """
            void heal(int amount){
              if (amount > 0) {
                print(amount);
              }
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.perFunctionMetrics["max_complexity_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_rloc_per_function"]).isEqualTo(3.0)
    }

    @Test
    fun `should measure a body that a comment separates from its signature`() {
        // Arrange
        val code = """
            int sign(int value) // keeps the sign
            {
              if (value > 0) return 1;
              return 0;
            }
            void rest() /* sleeps */ {
              print('zzz');
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.perFunctionMetrics["max_complexity_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_rloc_per_function"]).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["min_rloc_per_function"]).isEqualTo(1.0)
    }

    @Test
    fun `should measure an expression body and an async body`() {
        // Arrange
        val code = """
            int twice(int value) =>
                value * 2;
            Future<void> load(String path, int retries) async {
              await read(path);
              await read(path);
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["min_rloc_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_rloc_per_function"]).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(2.0)
    }

    @Test
    fun `should give a local function its own entry in the per function metrics`() {
        // Arrange
        val code = """
            List<Creature> initiativeOrder(List<Creature> creatures) {
              int rank(Creature creature, int depth) {
                if (depth > 3) return 0;
                return rank(creature, depth + 1);
              }
              return creatures;
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.numberOfFunctions).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["min_parameters_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_complexity_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_rloc_per_function"]).isEqualTo(2.0)
        assertThat(result.perFunctionMetrics["min_rloc_per_function"]).isEqualTo(1.0)
    }

    @Test
    fun `should count line, block and documentation comments`() {
        // Arrange
        val code = """
            /// A creature that roams the cellar.
            /// Centaurs share hit points.
            /* Counts the treasure
               hoard a creature guards. */
            class Creature {} // trailing
            /** A doc block */
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.commentLines).isEqualTo(6.0)
    }

    @Test
    fun `should not count comment lines as real lines of code`() {
        // Arrange
        val code = """
            /// A creature.
            class Creature {
              // Rolls initiative.
              void roll() {}
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.realLinesOfCode).isEqualTo(3.0)
    }

    @Test
    fun `should count every line of a multi-line string as a real line of code`() {
        // Arrange
        val code = """
            const lair = '''
            dark
            damp
            ''';
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.realLinesOfCode).isEqualTo(4.0)
    }

    @Test
    fun `should count a chain of four calls once and a chain of three not at all`() {
        // Arrange
        val code = """
            void describe(Creature creature) {
              creature.name.trim().toLowerCase().split(' ').where(isWord).toList();
              creature.speeds.map(format).join(',').trim();
              creature.speeds.first.name.length;
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.messageChains).isEqualTo(1.0)
    }

    @Test
    fun `should not count cascade sections as a message chain`() {
        // Arrange
        val code = """
            void build() {
              final creature = Creature()..heal()..rest()..roam()..sleep();
            }
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(code, Language.DART)

        // Assert
        assertThat(result.messageChains).isEqualTo(0.0)
    }
}
