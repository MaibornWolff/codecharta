import 'package:cellars_and_centaurs/cellars_and_centaurs.dart';
import 'package:flutter_test/flutter_test.dart';

class StableCreatures implements Creatures {
  final saved = <Creature>[];

  @override
  Creature byId(CreatureId id) => saved.firstWhere((creature) => creature.id == id);

  @override
  void save(Creature creature) => saved.add(creature);
}

void main() {
  test('should save creature to the stable', () {
    // Arrange
    final stable = StableCreatures();
    final service = CreatureService(stable);
    // ignore: non_constant_identifier_names
    const walking_speed = Speed(SpeedType.walking, 30);
    final creature = Creature(CreatureId('c-1'), 'Chiron', HitPoints.init(40), const ArmorClass(14), [walking_speed]);

    // Act
    service.save(creature);

    // Assert
    expect(service.find(CreatureId('c-1')), creature);
  });
}
