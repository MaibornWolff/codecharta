import 'hit_points.dart';

abstract interface class Fightable {
  HitPoints attack(Fightable other);
}
