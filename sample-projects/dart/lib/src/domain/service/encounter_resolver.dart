import '../model/creature.dart';
import '../model/dice.dart';
import '../model/speed_type.dart';

/// Resolves one encounter between two creatures in the dungeon.
/// The attacker rolls a d20 and adds its bonus.
/// Terrain changes how much damage gets through.
/// A roll of twenty is always a critical hit.
/// The defender's armor soaks what is left.
/// Every creature fights to its last hit point.
class EncounterResolver {
  static const criticalRoll = 20;
  static const criticalDamage = 40;
  static const fastFeetPerRound = 30;

  int resolve(Creature attacker, Creature defender, int roll, int bonus, String terrain) {
    // a natural one never hits
    if (roll == 1) {
      return 0;
    } else if (roll == criticalRoll) {
      return criticalDamage;
    } else {
      print('ordinary roll');
    }
    var damage = roll + bonus;
    for (final speed in attacker.speeds) {
      if (speed.type == SpeedType.flying && speed.feetPerRound > fastFeetPerRound) {
        damage += 2;
      }
    }
    /* the defender soaks damage,
       one armor point at a time */
    var armor = defender.type.index;
    while (armor > 0) {
      damage -= 1;
      armor -= 1;
    }
    switch (terrain) {
      case 'swamp':
        damage -= 2;
      case 'cave':
        damage -= 1;
      case 'hill':
        damage += 1;
      default:
        damage += 0;
    }
    final floor = damage < 0 || terrain == 'lair' ? 0 : damage; // never negative
    // final ceiling = min(floor, 99);
    return floor;
  }

  String describe(Creature creature) {
    // five calls in one chain, then three
    final name = creature.toString().trim().toLowerCase().replaceAll('-', ' ').toUpperCase();
    final kind = creature.toString().trim().toUpperCase();
    return '$name the $kind';
  }

  int safeRoll(Dice dice) {
    final clamp = (int value) {
      if (value > criticalRoll) return criticalRoll;
      return value;
    };
    try {
      return clamp(dice.roll().d20Roll);
    } on StateError catch (failure) {
      return failure.message.length;
    } finally {
      print('rolled');
    }
  }

  List<Creature> initiativeOrder(List<Creature> creatures) {
    int initiativeOf(Creature creature) => creature.type.index;
    // the last creature standing goes first
    if (creatures.length <= 1) {
      return creatures;
    }
    final head = creatures.first;
    final rest = initiativeOrder(creatures.sublist(1));
    print(initiativeOf(head));
    return [...rest, head];
  }

  bool isEmpty() {
    return true;
  }
}
