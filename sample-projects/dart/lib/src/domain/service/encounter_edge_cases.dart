/// Constructs a parser is likely to miss, one top-level declaration each.
library;

import '../model/armor_class.dart';
import '../model/centaur.dart';
import '../model/creature.dart';
import '../model/creature_id.dart';
import '../model/dice.dart';
import '../model/fightable.dart';
import '../model/hit_points.dart';
import '../model/lair.dart';
import '../model/no_such_creature_exception.dart';
import '../model/roams.dart';
import '../model/speed.dart';
import '../model/speed_type.dart';
import '../model/zentaurenhoehle.dart';

String nullCoalescing(String? name) => name ?? 'nameless';

String nullAwareAssignment(String? name) {
  name ??= 'nameless';
  return name;
}

int? nullAwareAccess(Creature? creature) => creature?.name.length;

String nullAssertion(String? name) => name!;

List<int> cascade() => <int>[]..add(1)..add(2)..add(3)..add(4);

void nullAwareCascade(List<int>? rolls) {
  rolls
    ?..add(1)
    ..add(2);
}

List<int> spreadNullAware(List<int>? rolls) => [0, ...?rolls];

List<String> collectionIf(bool lucky) => ['roll', if (lucky) 'crit'];

List<String> collectionIfElse(bool lucky) => [if (lucky) 'crit' else 'miss'];

List<int> collectionFor(List<int> rolls) => [for (final roll in rolls) roll * 2];

String switchExpression(SpeedType type) => switch (type) {
      SpeedType.walking => 'walks',
      SpeedType.flying => 'flies',
      _ => 'moves',
    };

String switchExpressionGuard(int roll) => switch (roll) {
      20 => 'critical',
      int value when value > 15 => 'strong',
      _ => 'weak',
    };

String switchStatementPattern(Object value) {
  switch (value) {
    case int roll when roll > 10:
      return 'high';
    case String name:
      return name;
    default:
      return 'other';
  }
}

String logicalOrPattern(int roll) {
  switch (roll) {
    case 1 || 2:
      return 'fumble';
    default:
      return 'roll';
  }
}

String emptyCaseFallthrough(int roll) {
  switch (roll) {
    case 1:
    case 2:
      return 'low';
    case 20:
      return 'high';
  }
  return 'middle';
}

int ifCase(Object value) {
  if (value case int roll when roll > 10) {
    return roll;
  }
  return 0;
}

int recordDestructuring((int, int) pair) {
  final (low, high) = pair;
  return high - low;
}

({int low, int high}) namedRecord(int roll) => (low: roll - 1, high: roll + 1);

(HitPoints, ArmorClass) recordType(Creature creature) => (creature.hitPoints, creature.armorClass);

int objectPattern(Creature creature) {
  final Creature(:hitPoints, :armorClass) = creature;
  return hitPoints.current + armorClass.value;
}

sealed class Outcome {}

class Slain extends Outcome {
  final CreatureId victim;

  Slain(this.victim);
}

class Fled extends Outcome {
  final Lair refuge;

  Fled(this.refuge);
}

String sealedExhaustive(Outcome outcome) => switch (outcome) {
      Slain(:final victim) => 'slain ${victim.value}',
      Fled() => 'fled',
    };

int doWhile(int roll) {
  var tries = 0;
  do {
    tries++;
  } while (tries < roll);
  return tries;
}

int whileWithBreak(List<int> rolls) {
  var index = 0;
  while (true) {
    if (index >= rolls.length) break;
    index++;
  }
  return index;
}

int labelledBreak(List<List<int>> grid) {
  var found = 0;
  outer:
  for (final row in grid) {
    for (final cell in row) {
      if (cell == 20) {
        found = cell;
        break outer;
      }
    }
  }
  return found;
}

int labelledContinue(List<List<int>> grid) {
  var sum = 0;
  rows:
  for (final row in grid) {
    for (final cell in row) {
      if (cell < 0) continue rows;
      sum += cell;
    }
  }
  return sum;
}

void assertStatement(int roll) {
  assert(roll > 0 && roll <= 20, 'a d20 roll');
}

bool shortCircuit(bool lucky, bool strong, bool cursed) => lucky && strong || cursed;

String ternaryNested(int roll) => roll == 20 ? 'crit' : roll == 1 ? 'fumble' : 'hit';

String interpolatedConditional(bool hit) => 'You ${hit ? 'hit' : 'miss'} the dragon';

int throwExpression(int? roll) => roll ?? (throw ArgumentError('no roll'));

int multipleOnCatch(Dice dice) {
  try {
    return dice.roll().d20Roll;
  } on NoSuchCreatureException {
    return -1;
  } on StateError catch (error) {
    return error.message.length;
  } catch (error, stack) {
    print(stack);
    rethrow;
  }
}

String typeTests(Object candidate) {
  if (candidate is Centaur) return 'centaur';
  if (candidate is! Creature) return 'thing';
  return (candidate as Creature).name;
}

Future<int> asyncAwait(Future<int> roll) async {
  final value = await roll;
  return value;
}

Future<int> awaitFor(Stream<int> rolls) async {
  var sum = 0;
  await for (final roll in rolls) {
    sum += roll;
  }
  return sum;
}

Stream<int> asyncGenerator(int count) async* {
  for (var turn = 1; turn <= count; turn++) {
    yield turn;
  }
}

Iterable<int> syncGenerator(int count) sync* {
  var turn = 0;
  while (turn < count) {
    yield turn++;
  }
}

Iterable<int> yieldStar(Iterable<int> rolls) sync* {
  yield* rolls;
}

int lateVariable() {
  late final int roll;
  roll = 4;
  return roll;
}

class Initiative {
  int _value = 0;

  int get value => _value;

  set value(int next) {
    if (next >= 0) _value = next;
  }
}

class Pack {
  final List<Creature> members;

  Pack(this.members);

  Pack.empty() : members = [];

  Pack.of(Creature leader, Creature follower) : members = [leader, follower];
}

class Herd {
  final int size;

  Herd._(this.size);

  factory Herd(int size) {
    if (size < 0) throw ArgumentError.value(size);
    return Herd._(size);
  }
}

class Rune {
  final String mark;

  const Rune(this.mark);
}

class Torch {
  final int light;

  Torch(this.light);

  Torch.dim() : this(1);
}

class Gate {
  final int width;

  Gate(int width)
      : assert(width > 0),
        width = width * 2;
}

class Gold {
  final int coins;

  const Gold(this.coins);

  Gold operator +(Gold other) => Gold(coins + other.coins);

  bool operator >(Gold other) => coins > other.coins;
}

class Tables {
  static int lookup(int roll) => roll ~/ 2;
}

abstract class Tactic {
  int choose(List<Creature> foes);
}

extension DiceRollChecks on DiceRoll {
  bool get isCritical => d20Roll == 20;

  bool beats(int target) => d20Roll >= target;
}

extension type Feet(int value) {
  Feet operator +(Feet other) => Feet(value + other.value);

  bool get isFast => value > 30;
}

mixin Swimming {
  int swimFeet(int depth) {
    if (depth > 10) return 20;
    return 30;
  }
}

enum Weather {
  rain(2),
  fog(1);

  final int penalty;

  const Weather(this.penalty);

  int apply(int roll) => roll - penalty;
}

int optionalPositional(int roll, [int bonus = 0, int? penalty]) => roll + bonus - (penalty ?? 0);

int namedParameters({required int roll, int bonus = 0}) => roll + bonus;

typedef Rule = int Function(int roll);

int functionTypedef(Rule rule) => rule(10);

Iterable<String> tearOff(List<int> rolls) => rolls.map(describeRoll);

String describeRoll(int roll) => 'rolled $roll';

int closures(List<int> rolls) {
  final doubled = rolls.map((roll) => roll * 2);
  final total = doubled.fold<int>(0, (sum, roll) {
    return sum + roll;
  });
  return total;
}

int closureParameterType(List<Object> items) => items.whereType<Speed>().map((Speed speed) => speed.feetPerRound).length;

int localFunction(int roll) {
  int clamp(int value) {
    if (value > 20) return 20;
    return value;
  }

  return clamp(roll);
}

T strongest<T extends Fightable>(List<T> fighters) => fighters.first;

List<CreatureId> genericLiteral() => <CreatureId>[];

@Roams('stable')
int annotationOnly() => 3;

int germanType(Zentaurenhoehle hoehle) => hoehle.bewohner.length;

String messageChain(String text) => text.trim().toLowerCase().trim().toUpperCase();

external int externalFunction(int roll);

String commentMarkersInStrings() {
  const path = 'cellar//dungeon';
  const block = '/* not a comment */';
  const doc = '/// nor this';
  return '$path $block $doc';
}

String multiLineString() {
  return '''
The centaur gallops
// through the cellar
''';
}

String rawString() => r'C:\cellar\$dungeon';

/* outer /* inner */ still a comment */
int nestedBlockComment() => 1;

/** A doc block in the old style. */
/// A doc line in the new style.
int docCommentStyles() => 2;
