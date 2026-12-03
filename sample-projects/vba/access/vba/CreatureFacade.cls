VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "CreatureFacade"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = True
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private Const STABLE_NAME As String = "centaur-stable"

Private mService As CreatureService

Public Property Get StandardCreatureType() As CreatureType
    StandardCreatureType = ctMonstrosity
End Property

Public Function Create() As Creature
    ' Rolls initiative for every creature in the dungeon before the encounter starts.
    Dim key As CreatureId
    Dim health As HitPoints
    Dim defense As ArmorClass
    Dim result As Creature
    Dim kind As SpeedType
    Dim pace As Speed
    Set key = New CreatureId
    key.Generate
    Set health = New HitPoints
    health.Init MAX_HIT_POINTS
    Set defense = New ArmorClass
    defense.Init 12, 2
    Set result = New Creature
    result.Init key, StandardCreatureType, health, defense
    For kind = stWalking To stClimbing
        Set pace = New Speed
        pace.Init kind, 30
        result.AddSpeed pace
    Next kind
    Service.Save result
    Debug.Print STABLE_NAME & ": " & result.RollInitiative
    Set Create = result
End Function

Private Property Get Service() As CreatureService
    If mService Is Nothing Then
        Set mService = New CreatureService
        mService.Init New PersistedCreatures
    End If
    Set Service = mService
End Property
