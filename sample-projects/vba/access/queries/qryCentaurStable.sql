SELECT qryCreatures.Id, qryCreatures.Name, ToHitPointText([HitPointsMax]) AS HitPointText
FROM qryCreatures
WHERE qryCreatures.CreatureType=[Forms]![frmCreature]![cboCreatureType];
