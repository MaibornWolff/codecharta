import 'model.dart';

class Game {
  final int creature = 0;

  void play(int dice) {
    final speed = dice + creature;
    print(speed);
  }
}
