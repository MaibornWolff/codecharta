import 'package:logging/logging.dart';

import '../domain/model/armor_class.dart';
import '../domain/model/creature.dart';
import '../domain/model/creature_id.dart';
import '../domain/model/creature_type.dart';
import '../domain/model/hit_points.dart';
import '../domain/model/roams.dart';
import '../domain/model/speed.dart';
import '../domain/model/speed_type.dart';
import '../domain/service/creature_service.dart';
import 'creature_description.dart';
import 'dto/creature.dart' as dto;

class CreatureFacade {
  static const standardCreatureType = CreatureType.monstrosity;
  static const stableName = 'centaur-stable';
  static final _log = Logger('CreatureFacade');

  final CreatureService service;

  CreatureFacade(this.service);

  @Roams('cellar')
  dto.Creature create(String name, int hitPoints, int armorClass) {
    // Rolls initiative for every creature in the dungeon before the encounter starts.
    final speeds = [for (final type in SpeedType.values) Speed(type, 30)];
    final creature = Creature(CreatureId.random(), name, HitPoints.init(hitPoints), ArmorClass(armorClass), speeds);
    service.save(creature);
    _log.info('${creature.title} moved into the $stableName');
    return dto.Creature(creature.id.value, creature.name);
  }
}
