VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Creature"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

' A creature that roams the cellar. Centaurs, beasts and dragons all share hit points, armor class and speeds.

Implements IFightable

Private mId As CreatureId
Private mKind As CreatureType
Private mHealth As HitPoints
Private mDefense As ArmorClass
Private mSpeeds As Collection

Public Sub Init(ByVal id As CreatureId, ByVal kind As CreatureType, ByVal health As HitPoints, ByVal defense As ArmorClass)
    Set mId = id
    mKind = kind
    Set mHealth = health
    Set mDefense = defense
    Set mSpeeds = New Collection
End Sub

Public Property Get Id() As CreatureId
    Set Id = mId
End Property

Public Property Get Kind() As CreatureType
    Kind = mKind
End Property

Public Property Get Health() As HitPoints
    Set Health = mHealth
End Property

Public Property Get Defense() As ArmorClass
    Set Defense = mDefense
End Property

Public Property Get Speeds() As Collection
    Set Speeds = mSpeeds
End Property

Public Sub AddSpeed(ByVal value As Speed)
    mSpeeds.Add value
End Sub

Public Function IsStandard() As Boolean
    IsStandard = (mKind = CreatureFacade.StandardCreatureType)
End Function

Public Function RollInitiative() As Integer
    RollInitiative = RollD20()
End Function

Private Function IFightable_Attack(ByVal target As IFightable, ByVal roll As Integer) As Integer
    If roll >= target.Defense.Total Then IFightable_Attack = roll
End Function

Private Property Get IFightable_Defense() As ArmorClass
    Set IFightable_Defense = mDefense
End Property
