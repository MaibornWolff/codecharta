VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "ArmorClass"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private mBase As Integer
Private mBonus As Integer

Public Sub Init(ByVal base As Integer, Optional ByVal bonus As Integer = 0)
    mBase = base
    mBonus = bonus
End Sub

Public Property Get Total() As Integer
    Total = mBase + mBonus
End Property
