Attribute VB_Name = "modDice"
Option Compare Database
Option Explicit

Public Type DiceRoll
    Sides As Integer
    Total As Integer
End Type

Public Function RollD20() As Integer
    RollD20 = Int(Rnd * 20) + 1
End Function

Public Function RollMany(ByVal count As Integer, ByVal sides As Integer) As DiceRoll
    Dim result As DiceRoll
    Dim index As Integer
    result.Sides = sides
    For index = 1 To count
        result.Total = result.Total + Int(Rnd * sides) + 1
    Next index
    RollMany = result
End Function
