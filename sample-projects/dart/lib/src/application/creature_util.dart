import '../adapter/persistence/creature_entity.dart';
import '../domain/model/fightable.dart';
import '../domain/model/model.dart' hide Lair, Den;

/* Counts the treasure hoard a creature guards. */
class CreatureUtil {
  static const maxArmor = 30;

  static Creature toCreature(CreatureEntity entity) => Creature(
        CreatureId(entity.id),
        entity.name,
        HitPoints.init(entity.hitPoints),
        ArmorClass(entity.armorClass),
        [for (final MapEntry(:key, :value) in entity.speeds.entries) Speed(SpeedType.values.byName(key), value)],
        type: CreatureType.values.byName(entity.type),
      );

  static CreatureEntity toEntity(Creature creature) => CreatureEntity(
        creature.id.value,
        creature.name,
        creature.type.name,
        creature.hitPoints.current,
        creature.armorClass.value,
        {for (final speed in creature.speeds) speed.type.name: speed.feetPerRound},
      );
}
