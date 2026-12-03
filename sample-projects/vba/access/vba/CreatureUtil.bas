Attribute VB_Name = "CreatureUtil"
Option Compare Database
Option Explicit

' Counts the treasure hoard _
  a creature guards.
Public Function CountHoard(ByVal guardian As Creature, ByVal coins As Long) As Long
    Dim XPValue As Long
    XPValue = coins \ 10
    CountHoard = coins + XPValue
End Function

Public Function Summary(ByVal value As Creature) As String
    Summary = value.Id.Value & " (" & ToHitPointText(value.Health.Current) & ")"
End Function

Public Function ToHitPointText(ByVal points As Long) As String
    ToHitPointText = points & " / " & MAX_HIT_POINTS & " hit points"
End Function
