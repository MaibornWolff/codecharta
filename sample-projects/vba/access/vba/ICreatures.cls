VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "ICreatures"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

'@Interface

Public Sub Save(ByVal value As Creature)
End Sub

Public Function FindById(ByVal id As CreatureId) As Creature
End Function
