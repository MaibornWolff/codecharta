VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Centaur"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Implements IFightable

Private mBody As Creature

Public Sub Init(ByVal body As Creature)
    Set mBody = body
    mBody.AddSpeed Gallop()
End Sub

Public Property Get Body() As Creature
    Set Body = mBody
End Property

Private Function Gallop() As Speed
    Set Gallop = New Speed
    Gallop.Init stWalking, 50
End Function

Private Function IFightable_Attack(ByVal target As IFightable, ByVal roll As Integer) As Integer
    IFightable_Attack = roll + mBody.RollInitiative
End Function

Private Property Get IFightable_Defense() As ArmorClass
    Set IFightable_Defense = mBody.Defense
End Property
