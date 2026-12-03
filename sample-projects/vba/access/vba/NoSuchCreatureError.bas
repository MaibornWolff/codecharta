Attribute VB_Name = "NoSuchCreatureError"
Option Compare Database
Option Explicit

Public Const NO_SUCH_CREATURE As Long = vbObjectError + 1001

Public Sub RaiseNoSuchCreature(ByVal creatureId As String)
    Err.Raise NO_SUCH_CREATURE, "NoSuchCreatureError", "No such creature in the dungeon: " & creatureId
End Sub
