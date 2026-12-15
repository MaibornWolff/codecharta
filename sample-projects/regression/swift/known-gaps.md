# Known gaps: Swift

The probes of this folder whose output deviates from their `expected.txt` today, against the rules in
`analysis/analysers/parsers/DependencyParser/docs/name-resolution/swift.md`. In each block, `missing <line>` is an
expected line the parser does not draw yet and `extra <line>` a wrong line it draws; `ProbeRegressionTest` fails once a
gap closes, and the closed lines are deleted here.

## spec-attributes

The dependency parser does not read Swift yet.

```text
missing file Creature.swift -> CellarActor.swift
missing file Creature.swift -> Macros.swift
missing file Creature.swift -> NonNegative.swift
missing file Creature.swift -> RuleBuilder.swift
missing leaf Creature.swift#Creature -> CellarActor.swift#CellarActor
missing leaf Creature.swift#Creature -> Macros.swift#Tracked
missing leaf Creature.swift#Creature -> Macros.swift#roll
missing leaf Creature.swift#Creature -> NonNegative.swift#NonNegative
missing leaf Creature.swift#Creature -> RuleBuilder.swift#RuleBuilder
```

## spec-block-scope

The dependency parser does not read Swift yet.

```text
missing file Encounter.swift -> Globals.swift
missing leaf Encounter.swift#Encounter -> Globals.swift#armor
missing leaf Encounter.swift#Encounter -> Globals.swift#bonus
```

## spec-conditional-compilation

The dependency parser does not read Swift yet.

```text
missing file Platform.swift -> Screen.swift
missing file Platform.swift -> Terminal.swift
missing leaf Platform.swift#Platform -> Screen.swift#Screen
missing leaf Platform.swift#Platform -> Terminal.swift#Terminal
```

## spec-exported-import

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Cellar/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Cellar/Speed.swift#Speed
```

## spec-extension-conformance

The dependency parser does not read Swift yet.

```text
missing file Centaur+Wanderer.swift -> Centaur.swift
missing file Centaur+Wanderer.swift -> Wanderer.swift
missing leaf Centaur+Wanderer.swift#Centaur -> Centaur.swift#Centaur usage=part_of
missing leaf Centaur+Wanderer.swift#Centaur -> Wanderer.swift#Wanderer usage=implementation
```

## spec-extension-library-type

The dependency parser does not read Swift yet.

```text
missing file Array+Fightable.swift -> Creature.swift
missing file String+Creature.swift -> Creature.swift
missing leaf Array+Fightable.swift#Array -> Creature.swift#Creature
missing leaf String+Creature.swift#String -> Creature.swift#Creature
```

## spec-extension-member-call

The dependency parser does not read Swift yet.

```text
missing file Creature+Description.swift -> Creature.swift
missing file Facade.swift -> Creature.swift
missing leaf Creature+Description.swift#Creature -> Creature.swift#Creature usage=part_of
missing leaf Facade.swift#Facade -> Creature.swift#Creature
```

## spec-extension-nested-type

The dependency parser does not read Swift yet.

```text
missing file Creature+Kind.swift -> Creature.swift
missing file Creature.swift -> Creature+Kind.swift
missing leaf Creature+Kind.swift#Creature -> Creature.swift#Creature usage=part_of
missing leaf Creature.swift#Creature -> Creature+Kind.swift#Kind
```

## spec-extension-part

The dependency parser does not read Swift yet.

```text
missing file Creature+Description.swift -> Centaur.swift
missing file Creature+Description.swift -> Creature.swift
missing leaf Creature+Description.swift#Creature -> Centaur.swift#Centaur
missing leaf Creature+Description.swift#Creature -> Creature.swift#Creature usage=part_of
```

## spec-extension-same-file

The dependency parser does not read Swift yet.

```text
missing file Creature.swift -> Speed.swift
missing leaf Creature.swift#Creature -> Speed.swift#Speed
```

## spec-implicit-member

The dependency parser does not read Swift yet.

```text
missing file Encounter.swift -> SpeedType.swift
missing leaf Encounter.swift#Encounter -> Encounter.swift#Monster
missing leaf Encounter.swift#Encounter -> SpeedType.swift#SpeedType
```

## spec-import-ambiguous

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Attic/Speed.swift
missing file Sources/Tavern/Guest.swift -> Sources/Cellar/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Attic/Speed.swift#Speed
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Cellar/Speed.swift#Speed
```

## spec-import-module

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Cellar/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Cellar/Speed.swift#Speed
```

## spec-inheritance

The dependency parser does not read Swift yet.

```text
missing file Centaur.swift -> Creature.swift
missing file Centaur.swift -> Wanderer.swift
missing file Den.swift -> Fightable.swift
missing file Mood.swift -> Fightable.swift
missing file Wanderer.swift -> Fightable.swift
missing leaf Centaur.swift#Centaur -> Creature.swift#Creature usage=inheritance
missing leaf Centaur.swift#Centaur -> Wanderer.swift#Wanderer usage=implementation
missing leaf Den.swift#Den -> Fightable.swift#Fightable usage=implementation
missing leaf Mood.swift#Mood -> Fightable.swift#Fightable usage=implementation
missing leaf Wanderer.swift#Wanderer -> Fightable.swift#Fightable usage=inheritance
```

## spec-inherited-nested-type

The dependency parser does not read Swift yet.

```text
missing file Centaur.swift -> Creature.swift
missing leaf Centaur.swift#Centaur -> Creature.swift#Creature usage=inheritance
missing leaf Centaur.swift#Centaur -> Creature.swift#Kind
```

## spec-library-import

The dependency parser does not read Swift yet.

```text
missing file Calendar.swift -> Date.swift
missing leaf Calendar.swift#Calendar -> Date.swift#Date
```

## spec-manifest

The dependency parser does not read Swift yet.

```text
missing file Sources/Cellar/Shop.swift -> Sources/Cellar/Products.swift
missing leaf Sources/Cellar/Shop.swift#Shop -> Sources/Cellar/Products.swift#products
```

## spec-member-over-module

The dependency parser does not read Swift yet.

```text
missing leaf Creature.swift#Creature -> Creature.swift#Kind
```

## spec-module-name

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/cellar-core/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/cellar-core/Speed.swift#Speed
```

## spec-module-qualified

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Cellar/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Cellar/Speed.swift#Speed
```

## spec-nested-in-extension

The dependency parser does not read Swift yet.

```text
missing file DTO+Creature.swift -> DTO.swift
missing file DTO+Creature.swift -> Speed.swift
missing file Facade.swift -> DTO+Creature.swift
missing leaf DTO+Creature.swift#Creature -> Speed.swift#Speed
missing leaf DTO+Creature.swift#DTO -> DTO.swift#DTO usage=part_of
missing leaf Facade.swift#Facade -> DTO+Creature.swift#Creature
```

## spec-nested-type

The dependency parser does not read Swift yet.

```text
missing file Facade.swift -> DTO.swift
missing leaf Facade.swift#Facade -> DTO.swift#Creature
```

## spec-no-package

The dependency parser does not read Swift yet.

```text
missing file Service/Creature.swift -> Model/Speed.swift
missing leaf Service/Creature.swift#Creature -> Model/Speed.swift#Speed
```

## spec-own-over-import

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Tavern/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Tavern/Speed.swift#Speed
```

## spec-package-targets

The dependency parser does not read Swift yet.

```text
missing file Lib/Tavern/Guest.swift -> Lib/Tavern/Speed.swift
missing file Sources/Cellar/Creature.swift -> Sources/Cellar/Speed.swift
missing leaf Lib/Tavern/Guest.swift#Guest -> Lib/Tavern/Speed.swift#Speed
missing leaf Sources/Cellar/Creature.swift#Creature -> Sources/Cellar/Speed.swift#Speed
```

## spec-pattern-variable

The dependency parser does not read Swift yet.

```text
missing leaf Hoard.swift#Hoard -> Hoard.swift#Loot
```

## spec-private-top-level

The dependency parser does not read Swift yet.

```text
missing file Cave.swift -> Helper.swift
missing leaf Cave.swift#Cave -> Helper.swift#Helper
missing leaf Den.swift#Den -> Den.swift#Helper
missing leaf Lair.swift#Lair -> Lair.swift#Helper
```

## spec-scoped-import

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Cellar/Speed.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Cellar/Speed.swift#Speed
```

## spec-static-member

The dependency parser does not read Swift yet.

```text
missing file Encounter.swift -> Centaur.swift
missing file Encounter.swift -> Creature.swift
missing file Encounter.swift -> CreatureType.swift
missing file Encounter.swift -> HitPoints.swift
missing leaf Encounter.swift#Encounter -> Centaur.swift#Centaur
missing leaf Encounter.swift#Encounter -> Creature.swift#Creature
missing leaf Encounter.swift#Encounter -> CreatureType.swift#CreatureType
missing leaf Encounter.swift#Encounter -> HitPoints.swift#HitPoints
```

## spec-test-target

The dependency parser does not read Swift yet.

```text
missing file Tests/CellarTests/CreatureTests.swift -> Sources/Cellar/Creature.swift
missing leaf Tests/CellarTests/CreatureTests.swift#CreatureTests -> Sources/Cellar/Creature.swift#Creature
```

## spec-top-level-function

The dependency parser does not read Swift yet.

```text
missing file Encounter.swift -> Dice.swift
missing leaf Encounter.swift#Encounter -> Dice.swift#rollD20
missing leaf Encounter.swift#Encounter -> Dice.swift#sides
```

## spec-type-positions

The dependency parser does not read Swift yet.

```text
missing file Centaur.swift -> Creature.swift
missing file Encounter.swift -> Centaur.swift
missing file Encounter.swift -> Creature.swift
missing file Encounter.swift -> CreatureId.swift
missing file Encounter.swift -> DiceError.swift
missing file Encounter.swift -> Fightable.swift
missing file Encounter.swift -> Lair.swift
missing file Encounter.swift -> Speed.swift
missing file Encounter.swift -> Wanderer.swift
missing leaf Centaur.swift#Centaur -> Creature.swift#Creature usage=inheritance
missing leaf Encounter.swift#Encounter -> Centaur.swift#Centaur
missing leaf Encounter.swift#Encounter -> Creature.swift#Creature
missing leaf Encounter.swift#Encounter -> CreatureId.swift#CreatureId
missing leaf Encounter.swift#Encounter -> DiceError.swift#DiceError
missing leaf Encounter.swift#Encounter -> Fightable.swift#Fightable
missing leaf Encounter.swift#Encounter -> Lair.swift#Lair
missing leaf Encounter.swift#Encounter -> Speed.swift#Speed
missing leaf Encounter.swift#Encounter -> Wanderer.swift#Wanderer
```

## spec-type-shadows-module

The dependency parser does not read Swift yet.

```text
missing file Sources/Tavern/Guest.swift -> Sources/Tavern/Cellar.swift
missing leaf Sources/Tavern/Guest.swift#Guest -> Sources/Tavern/Cellar.swift#Cellar
```

## spec-typealias

The dependency parser does not read Swift yet.

```text
missing file Herd.swift -> Centaur.swift
missing file Stable.swift -> Herd.swift
missing leaf Herd.swift#Herd -> Centaur.swift#Centaur
missing leaf Stable.swift#Stable -> Herd.swift#Herd
```
