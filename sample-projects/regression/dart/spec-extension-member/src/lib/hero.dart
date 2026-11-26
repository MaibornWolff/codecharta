import 'creature_names.dart';
import 'dice_ext.dart' as dice;

class Hero {
  String title(Creature creature) => creature.displayName.capitalize();
  int roll(int sides) => sides.rolled;
}
