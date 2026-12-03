SELECT qryCreatures.Name, Sum(tblHoards.Coins) AS Hoard
FROM (qryCreatures INNER JOIN tblHoards ON qryCreatures.Id = tblHoards.CreatureId) INNER JOIN qryCentaurStable ON qryCreatures.Id = qryCentaurStable.Id
GROUP BY qryCreatures.Name;
