import 'dice.dart';

class Game {
  int count = 0;

  void reroll() {
    final dice = count;
    print(dice);
  }

  int play() => dice + count;
}
