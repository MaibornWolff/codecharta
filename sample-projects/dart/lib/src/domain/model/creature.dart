import 'package:cellars_and_centaurs/src/application/application.dart';

import 'armor_class.dart';
import 'creature_id.dart';
import 'creature_type.dart';
import 'fightable.dart';
import 'hit_points.dart';
import 'speed.dart';

/// A creature that roams the cellar. Centaurs, beasts and dragons all share hit points, armor class and speeds.
class Creature implements Fightable {
  // ignore: constant_identifier_names
  static const XPValue = 50;

  final CreatureId id;
  final String name;
  final CreatureType type;
  final HitPoints hitPoints;
  final ArmorClass armorClass;
  final List<Speed> speeds;

  Creature(this.id, this.name, this.hitPoints, this.armorClass, this.speeds, {CreatureType? type})
      : type = type ?? CreatureFacade.standardCreatureType;

  @override
  HitPoints attack(Fightable other) => hitPoints.takeDamage(armorClass.value);
}
