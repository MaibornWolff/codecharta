import 'package:flutter/material.dart';

import '../../application/application.dart';
import '../../domain/model/creature.dart';
import 'speed_badge.dart';

class CreatureCard extends StatelessWidget {
  final Creature creature;
  final bool wandering;

  const CreatureCard({super.key, required this.creature, this.wandering = false});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Column(
        children: [
          Text(creature.title, style: Theme.of(context).textTheme.titleLarge),
          if (wandering) const Text('Wandering centaur'),
          Text(creature.hitPoints.current > 0 ? 'standing' : 'fallen'),
          ...creature.speeds.map((speed) => SpeedBadge(speed: speed)),
        ],
      ),
    );
  }
}
