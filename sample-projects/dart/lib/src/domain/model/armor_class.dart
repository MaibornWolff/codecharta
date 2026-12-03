class ArmorClass {
  final int value;

  const ArmorClass(this.value);

  bool isHitBy(int roll) => roll >= value;
}
