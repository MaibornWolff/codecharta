VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "EncounterResolver"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

' Resolves one encounter between two creatures.
' The attacker rolls against the armor class of the defender.
' Terrain and speed decide how far the attacker gets.
' A natural one always misses.
' The cellar is the worst place to fight.
' VBA has no doc comment: these six lines stand for one.

Private mRolls As Long

Public Function Resolve(ByVal attacker As Creature, ByVal defender As Creature, ByVal roll As Integer, ByVal bonus As Integer, ByVal terrain As String) As Integer
    Dim damage As Integer
    Dim reach As Integer
    Dim total As Integer
    Dim pace As Speed
    ' a natural one always misses
    If roll = 1 Then
        Resolve = 0
        Exit Function
    ElseIf roll = 20 Then
        damage = 12
    Else
        damage = 6
    End If
    ' count the speeds that let the attacker close in
    For Each pace In attacker.Speeds
        If pace.FeetPerRound > 0 And terrain <> "swamp" Then reach = reach + 1
    Next pace
    total = roll + bonus
    Do While total > 30
        total = total - 5 ' cap the roll
    Loop
    ' the terrain shifts the damage, _
      the cellar is the worst place to fight
    Select Case terrain
        Case "cellar"
            damage = damage - 2
        Case "dungeon"
            damage = damage - 1
        Case "lair"
            damage = damage + 3
        Case Else
            damage = damage + 0
    End Select
    ' damage = damage * 2
    Resolve = IIf(total >= defender.Defense.Total Or reach > 2, damage, 0)
End Function

Public Function Describe(ByVal subject As Creature) As String
    ' five calls in one chain, then three
    Dim remaining As Long
    Dim maximum As Long
    remaining = subject.Health().Damage(1).Rest().Damage(2).Current()
    maximum = subject.Health().Rest().Maximum()
    Describe = remaining & "/" & maximum
End Function

Public Function SafeRoll(ByVal die As Dice) As Integer
    On Error GoTo Fumble
    SafeRoll = die.Roll()
    If SafeRoll < 2 Then SafeRoll = 2
Cleanup:
    mRolls = mRolls + 1
    Exit Function
Fumble:
    SafeRoll = 1
    Resume Cleanup
End Function

Public Function InitiativeOrder(ByVal creatures As Collection) As Collection
    Dim first As Creature
    If creatures.Count < 2 Then
        Set InitiativeOrder = creatures
        Exit Function
    End If
    Set first = creatures(1)
    creatures.Remove 1
    Set InitiativeOrder = InitiativeOrder(creatures)
    InitiativeOrder.Add first, Before:=1
End Function

Public Function IsEmpty() As Boolean
    IsEmpty = (mRolls = 0)
End Function
