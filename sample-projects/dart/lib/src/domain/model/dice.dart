import 'package:dice_bag/dice_bag.dart';

class Dice {
  final DiceBag bag;

  Dice(this.bag);

  DiceRoll roll() => DiceRoll(rollD20(bag));
}

class DiceRoll {
  final int d20Roll;

  const DiceRoll(this.d20Roll);
}

int rollD20(DiceBag bag) => bag.draw(20);
