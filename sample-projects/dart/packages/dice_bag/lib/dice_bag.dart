import 'dart:math';

/// A bag that holds dice of every size.
class DiceBag {
  final Random _random;

  DiceBag([Random? random]) : _random = random ?? Random();

  int draw(int sides) => _random.nextInt(sides) + 1;
}
