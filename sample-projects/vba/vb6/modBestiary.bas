Attribute VB_Name = "modBestiary"
Option Explicit

Public Function BestiaryNames() As Variant
    BestiaryNames = Array("Centaur", "Dragon", "Beholder")
End Function

Public Function RollForCentaur() As Integer
    Randomize
    RollForCentaur = Int(Rnd * 20) + 1
End Function
