enum SpeedType {
  walking,
  flying,
  swimming,
  burrowing,
  climbing;

  bool get leavesTheGround => this == SpeedType.flying;
}
