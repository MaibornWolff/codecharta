VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Dice"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private mSides As Integer

Public Sub Init(ByVal sides As Integer)
    mSides = sides
End Sub

Public Function Roll() As Integer
    Roll = modDice.RollMany(1, mSides).Total
End Function

Public Function IsCritical() As Boolean
    Dim d20Roll As Integer
    d20Roll = RollD20()
    IsCritical = (d20Roll = 20)
End Function
