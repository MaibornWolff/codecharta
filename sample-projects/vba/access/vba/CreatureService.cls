VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "CreatureService"
Attribute VB_GlobalNameSpace = False
Attribute VB_Creatable = False
Attribute VB_PredeclaredId = False
Attribute VB_Exposed = False
Option Compare Database
Option Explicit

Private mCreatures As ICreatures

Public Sub Init(ByVal creatures As ICreatures)
    Set mCreatures = creatures
End Sub

Public Sub Save(ByVal value As Creature)
    mCreatures.Save value
End Sub

Public Function Find(ByVal id As CreatureId) As Creature
    Set Find = mCreatures.FindById(id)
End Function
