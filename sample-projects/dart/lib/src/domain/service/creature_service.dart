import 'package:logging/logging.dart';

import '../model/creature.dart';
import '../model/creature_id.dart';
import 'creatures.dart';

class CreatureService {
  static final _log = Logger('CreatureService');

  final Creatures creatures;

  CreatureService(this.creatures);

  Creature find(CreatureId id) => creatures.byId(id);

  void save(Creature creature) {
    _log.info('saving ${creature.name}');
    creatures.save(creature);
  }
}
